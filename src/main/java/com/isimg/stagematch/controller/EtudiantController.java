package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.ErrorMessage;
import com.isimg.stagematch.model.Etudiant;
import com.isimg.stagematch.service.CandidatureService;
import com.isimg.stagematch.service.EtudiantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/** Endpoints REST des étudiants : /api/etudiants */
@RestController
@RequestMapping("/api/etudiants")
@Tag(name = "Étudiants")
public class EtudiantController {

    private final EtudiantService etudiantService;
    private final CandidatureService candidatureService;

    public EtudiantController(EtudiantService etudiantService, CandidatureService candidatureService) {
        this.etudiantService = etudiantService;
        this.candidatureService = candidatureService;
    }

    @Operation(summary = "Lister les étudiants")
    @ApiResponse(responseCode = "200", description = "Liste récupérée avec succès")
    @GetMapping
    public List<Etudiant> lister() {
        return etudiantService.lister();
    }

    @Operation(summary = "Consulter un étudiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant trouvé"),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable (E-404-ETUDIANT)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}")
    public Etudiant consulter(@Parameter(description = "Identifiant de l'étudiant", example = "1", required = true)
                              @PathVariable("id") Long id) {
        return etudiantService.trouver(id);
    }

    @Operation(summary = "Inscrire un étudiant",
            description = "L'email est unique (sans tenir compte des majuscules) et enregistré en minuscules.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Étudiant créé"),
            @ApiResponse(responseCode = "400", description = "Données invalides (ex : email mal formé)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé (E-409-EMAIL)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    public ResponseEntity<Etudiant> creer(@Valid @RequestBody Etudiant etudiant) {
        Etudiant cree = etudiantService.creer(etudiant);
        return ResponseEntity.created(URI.create("/api/etudiants/" + cree.getId())).body(cree);
    }

    @Operation(summary = "Modifier un étudiant")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Étudiant modifié"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Email déjà utilisé par un autre étudiant",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{id}")
    public Etudiant modifier(@Parameter(description = "Identifiant de l'étudiant", example = "1", required = true)
                             @PathVariable("id") Long id,
                             @Valid @RequestBody Etudiant etudiant) {
        return etudiantService.modifier(id, etudiant);
    }

    @Operation(summary = "Supprimer un étudiant", description = "Supprime aussi ses candidatures.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Étudiant supprimé"),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@Parameter(description = "Identifiant de l'étudiant", example = "1", required = true)
                                          @PathVariable("id") Long id) {
        etudiantService.supprimer(id);
        candidatureService.supprimerCandidaturesDeLEtudiant(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "⭐ Recommandations d'offres pour un étudiant",
            description = "Offres encore ouvertes, classées par score de compatibilité décroissant, "
                    + "avec les compétences qu'il lui manque.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Recommandations classées"),
            @ApiResponse(responseCode = "404", description = "Étudiant introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}/recommandations")
    public List<MatchingResult> recommandations(@Parameter(description = "Identifiant de l'étudiant", example = "3", required = true)
                                                @PathVariable("id") Long id) {
        return candidatureService.recommandationsPourEtudiant(id);
    }
}
