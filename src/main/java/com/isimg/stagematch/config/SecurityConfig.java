package com.isimg.stagematch.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * Sécurité de l'API avec HTTP Basic Authentication (Spring Security).
 *
 * ⭐ BONUS par rapport au TP 4 :
 *  1. Mots de passe HACHÉS avec BCrypt (le TP utilisait {noop} = mot de passe en clair) ;
 *  2. TROIS rôles avec des droits différents (le TP n'avait qu'un seul utilisateur) ;
 *  3. Les erreurs 401 et 403 renvoient notre ErrorMessage JSON
 *     (dans le TP, elles étaient gérées par Spring Security, hors de l'ErrorMessage) ;
 *  4. API "stateless" : aucune session, les identifiants sont vérifiés à chaque requête.
 *
 * Comptes de test (usage local uniquement) :
 *  - etudiant   / etudiant123   → rôle ETUDIANT   : consulter, postuler, voir ses recommandations
 *  - entreprise / entreprise123 → rôle ENTREPRISE : gérer les offres, voir le matching, décider
 *  - admin      / admin123      → rôle ADMIN      : tous les droits (suppressions, gestion des étudiants)
 */
@Configuration
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private static final String ETUDIANT = "ETUDIANT";
    private static final String ENTREPRISE = "ENTREPRISE";
    private static final String ADMIN = "ADMIN";

    /** ⭐ BCrypt : hachage lent et salé, le standard pour stocker des mots de passe. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Utilisateurs en mémoire : les mots de passe sont hachés au démarrage, jamais stockés en clair. */
    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername("etudiant").password(encoder.encode("etudiant123")).roles(ETUDIANT).build(),
                User.withUsername("entreprise").password(encoder.encode("entreprise123")).roles(ENTREPRISE).build(),
                User.withUsername("admin").password(encoder.encode("admin123")).roles(ADMIN).build());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // API REST sans formulaires ni cookies de session → CSRF inutile
            .csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Documentation accessible sans authentification (exigence du cahier, section 9)
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/error").permitAll()

                // ----- Offres -----
                .requestMatchers(HttpMethod.GET, "/api/offres/*/matching").hasAnyRole(ENTREPRISE, ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/offres", "/api/offres/**").hasAnyRole(ENTREPRISE, ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/offres/**").hasAnyRole(ENTREPRISE, ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/offres", "/api/offres/**").hasRole(ADMIN)

                // ----- Étudiants -----
                .requestMatchers(HttpMethod.GET, "/api/etudiants/*/recommandations").hasAnyRole(ETUDIANT, ADMIN)
                .requestMatchers(HttpMethod.POST, "/api/etudiants", "/api/etudiants/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.PUT, "/api/etudiants/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/api/etudiants", "/api/etudiants/**").hasRole(ADMIN)

                // ----- Candidatures -----
                .requestMatchers(HttpMethod.POST, "/api/candidatures", "/api/candidatures/**").hasAnyRole(ETUDIANT, ADMIN)
                .requestMatchers(HttpMethod.PATCH, "/api/candidatures/**").hasAnyRole(ENTREPRISE, ADMIN)

                // Toute autre route de l'API (lectures GET...) : il suffit d'être authentifié
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll())
            .httpBasic(basic -> basic.authenticationEntryPoint(nonAuthentifie()))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(nonAuthentifie())
                .accessDeniedHandler(accesRefuse()));
        return http.build();
    }

    // ==================== Réponses JSON 401 / 403 ====================

    /** 401 : identifiants absents ou incorrects. */
    private AuthenticationEntryPoint nonAuthentifie() {
        return (request, response, e) -> {
            // En-tête exigé par la norme HTTP pour une réponse 401 en Basic Auth
            response.setHeader("WWW-Authenticate", "Basic realm=\"StageMatch\"");
            ecrireErreur(request, response, 401, "E-401",
                    "Authentification requise : identifiants absents ou incorrects (HTTP Basic)");
        };
    }

    /** 403 : utilisateur authentifié, mais son rôle n'autorise pas cette opération. */
    private AccessDeniedHandler accesRefuse() {
        return (request, response, e) -> ecrireErreur(request, response, 403, "E-403",
                "Accès refusé : l'utilisateur '" + utilisateur(request)
                        + "' n'a pas le rôle nécessaire pour " + request.getMethod() + " " + request.getRequestURI());
    }

    /**
     * Écrit un ErrorMessage JSON (même format que le GlobalExceptionHandler).
     * Ces erreurs se produisent dans les filtres de sécurité, AVANT les contrôleurs :
     * le @RestControllerAdvice ne peut donc pas les intercepter, d'où ce code dédié.
     */
    private static void ecrireErreur(HttpServletRequest req, HttpServletResponse res,
                                     int status, String code, String detail) throws IOException {
        log.warn("{} {} → {} {}", req.getMethod(), req.getRequestURI(), status, code);
        res.setStatus(status);
        res.setContentType("application/json");
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.getWriter().write("""
                {
                  "status" : %d,
                  "code" : "%s",
                  "detail" : "%s",
                  "path" : "%s",
                  "timestamp" : "%s"
                }""".formatted(status, code, json(detail), json(req.getRequestURI()), LocalDateTime.now()));
    }

    private static String utilisateur(HttpServletRequest req) {
        return req.getUserPrincipal() == null ? "anonyme" : req.getUserPrincipal().getName();
    }

    /** Échappe les caractères spéciaux pour produire un JSON valide. */
    private static String json(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
