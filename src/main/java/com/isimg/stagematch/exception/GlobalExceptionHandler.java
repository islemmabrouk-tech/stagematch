package com.isimg.stagematch.exception;

import com.isimg.stagematch.model.ErrorMessage;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * ⭐ GESTIONNAIRE CENTRAL DES ERREURS.
 *
 * Toutes les exceptions levées par les contrôleurs et les services arrivent ici
 * et sont transformées en un ErrorMessage JSON avec le bon code HTTP.
 *
 * Avantages par rapport au TP 4 :
 *  - plus aucun "if (... == null) return 404" dans les contrôleurs ;
 *  - les erreurs de JSON mal formé utilisent AUSSI notre ErrorMessage
 *    (le TP 4 reconnaissait que ce n'était pas le cas) ;
 *  - un seul endroit à modifier pour changer le format des erreurs.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final Pattern NOM_ENTRE_GUILLEMETS = Pattern.compile("\"([^\"]+)\"");

    // ==================== Erreurs métier ====================

    /** 404 : ressource métier introuvable (offre, étudiant, candidature). */
    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErrorMessage> introuvable(RessourceIntrouvableException e, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, e.getCode(), e.getMessage(), req);
    }

    /** 409 : règle métier violée (doublon, offre complète, transition interdite...). */
    @ExceptionHandler(ConflitException.class)
    public ResponseEntity<ErrorMessage> conflit(ConflitException e, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, e.getCode(), e.getMessage(), req);
    }

    // ==================== Erreurs de données (400) ====================

    /** 400 : @Valid a échoué → on renvoie TOUS les champs invalides en une seule fois. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorMessage> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        for (FieldError fe : e.getBindingResult().getFieldErrors()) {
            erreurs.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ErrorMessage body = new ErrorMessage(400, "E-400-VALIDATION",
                "Les données envoyées sont invalides (" + erreurs.size() + " erreur(s))",
                req.getRequestURI(), erreurs);
        log.warn("{} {} → 400 E-400-VALIDATION {}", req.getMethod(), req.getRequestURI(), erreurs);
        return ResponseEntity.badRequest().body(body);
    }

    /** 400 : validation des paramètres de méthode (Spring 6.1+). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorMessage> validationParametres(HandlerMethodValidationException e, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, "E-400-VALIDATION",
                "Un ou plusieurs paramètres de la requête sont invalides", req);
    }

    /** 400 : corps absent, JSON mal formé, champ inconnu, valeur d'enum ou de date invalide. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorMessage> jsonIllisible(HttpMessageNotReadableException e, HttpServletRequest req) {
        String detail = "JSON mal formé ou valeur au mauvais format (ex : date attendue AAAA-MM-JJ)";
        String message = e.getMessage() == null ? "" : e.getMessage();
        String cause = e.getMostSpecificCause().getMessage() == null ? "" : e.getMostSpecificCause().getMessage();

        if (message.startsWith("Required request body is missing")) {
            detail = "Le corps de la requête est obligatoire (JSON attendu)";
        } else if (champInconnu(e) != null) {
            detail = "Champ inconnu : \"" + champInconnu(e) + "\". Vérifiez l'orthographe des noms de champs.";
        } else if (cause.contains("not one of the values accepted")) {
            detail = "Valeur non autorisée pour un champ à liste fermée (ex : statut = EN_ATTENTE, ACCEPTEE ou REFUSEE)";
        }
        return reponse(HttpStatus.BAD_REQUEST, "E-400-JSON", detail, req);
    }

    /** 400 : mauvais type dans l'URL (ex : /api/offres/abc au lieu d'un nombre). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorMessage> mauvaisType(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        String type = e.getRequiredType() == null ? "?" : e.getRequiredType().getSimpleName();
        return reponse(HttpStatus.BAD_REQUEST, "E-400-PARAMETRE",
                "Le paramètre '" + e.getName() + "' doit être de type " + type
                        + " (valeur reçue : '" + e.getValue() + "')", req);
    }

    // ==================== Erreurs de protocole HTTP ====================

    /** 404 : adresse inconnue (ex : /api/inconnu). */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorMessage> routeInconnue(NoResourceFoundException e, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, "E-404-ROUTE",
                "Aucune ressource à l'adresse " + req.getRequestURI(), req);
    }

    /** 405 : méthode non autorisée (ex : DELETE /api/offres sans identifiant). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorMessage> methode(HttpRequestMethodNotSupportedException e, HttpServletRequest req) {
        return reponse(HttpStatus.METHOD_NOT_ALLOWED, "E-405",
                "La méthode " + e.getMethod() + " n'est pas autorisée sur " + req.getRequestURI()
                        + ". Méthodes acceptées : " + e.getSupportedHttpMethods(), req);
    }

    /** 415 : Content-Type non supporté (ex : text/plain au lieu de application/json). */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorMessage> typeNonSupporte(HttpMediaTypeNotSupportedException e, HttpServletRequest req) {
        return reponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "E-415",
                "Content-Type '" + e.getContentType() + "' non supporté : utilisez application/json", req);
    }

    /**
     * 406 : le client demande un format que l'API ne produit pas (ex : Accept: text/xml).
     * Le corps reste vide : on ne peut pas répondre en JSON à un client qui refuse le JSON.
     */
    @ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
    public ResponseEntity<Void> formatNonAcceptable(HttpMediaTypeNotAcceptableException e, HttpServletRequest req) {
        log.warn("{} {} → 406 (Accept : {})", req.getMethod(), req.getRequestURI(), req.getHeader("Accept"));
        return ResponseEntity.status(HttpStatus.NOT_ACCEPTABLE).build();
    }

    // ==================== Filet de sécurité ====================

    /** 500 : toute erreur imprévue. Le détail technique reste dans les logs, pas chez le client. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessage> inattendue(Exception e, HttpServletRequest req) {
        log.error("Erreur inattendue sur {} {}", req.getMethod(), req.getRequestURI(), e);
        return reponse(HttpStatus.INTERNAL_SERVER_ERROR, "E-500",
                "Erreur interne inattendue. Réessayez plus tard.", req);
    }

    // ---------- Outils ----------

    /**
     * Retrouve le nom du champ inconnu (ex : "titr") dans la chaîne des causes.
     * Fonctionne avec Jackson 2 et Jackson 3 (Spring Boot 4) sans dépendre de leur package.
     */
    private static String champInconnu(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t.getClass().getSimpleName().equals("UnrecognizedPropertyException")) {
                try {
                    Object nom = t.getClass().getMethod("getPropertyName").invoke(t);
                    if (nom != null) {
                        return nom.toString();
                    }
                } catch (ReflectiveOperationException ignore) {
                    // on tente l'extraction depuis le message ci-dessous
                }
            }
            String msg = t.getMessage();
            if (msg != null && msg.toLowerCase().contains("unrecognized")) {
                Matcher m = NOM_ENTRE_GUILLEMETS.matcher(msg);
                if (m.find()) {
                    return m.group(1);
                }
            }
        }
        return null;
    }

    private ResponseEntity<ErrorMessage> reponse(HttpStatus status, String code, String detail,
                                                 HttpServletRequest req) {
        log.warn("{} {} → {} {} : {}", req.getMethod(), req.getRequestURI(), status.value(), code, detail);
        return ResponseEntity.status(status)
                .body(new ErrorMessage(status.value(), code, detail, req.getRequestURI()));
    }
}
