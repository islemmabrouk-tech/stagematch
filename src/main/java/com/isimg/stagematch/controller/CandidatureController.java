package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.DecisionStatut;
import com.isimg.stagematch.model.Candidature;
import com.isimg.stagematch.model.ErrorMessage;
import com.isimg.stagematch.model.StatutCandidature;
import com.isimg.stagematch.service.CandidatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Endpoints REST des candidatures : /api/candidatures
 *
 * ⭐ PATCH (et non PUT) pour la décision : on modifie UN SEUL champ (le statut),
 *    pas la ressource entière. C'est l'usage correct des verbes HTTP en REST.
 */
@RestController
@RequestMapping("/api/candidatures")
@Tag(name = "Candidatures")
public class CandidatureController {

    private final CandidatureService candidatureService;

    public CandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    @Operation(summary = "Lister les candidatures", description = "Filtres facultatifs : offre, étudiant, statut.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste récupérée"),
            @ApiResponse(responseCode = "400", description = "Statut inconnu (E-400-PARAMETRE)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping
    public List<Candidature> lister(
            @Parameter(description = "Filtrer par offre", example = "1")
            @RequestParam(name = "offreId", required = false) Long offreId,
            @Parameter(description = "Filtrer par étudiant", example = "1")
            @RequestParam(name = "etudiantId", required = false) Long etudiantId,
            @Parameter(description = "Filtrer par statut")
            @RequestParam(name = "statut", required = false) StatutCandidature statut) {
        return candidatureService.lister(offreId, etudiantId, statut);
    }

    @Operation(summary = "Consulter une candidature")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Candidature trouvée"),
            @ApiResponse(responseCode = "404", description = "Candidature introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}")
    public Candidature consulter(@Parameter(description = "Identifiant de la candidature", example = "1", required = true)
                                 @PathVariable("id") Long id) {
        return candidatureService.trouver(id);
    }

    @Operation(summary = "Postuler à une offre",
            description = "Le client envoie etudiantId et offreId. Le serveur calcule lui-même le score, "
                    + "le statut (EN_ATTENTE) et la date : un score envoyé par le client est ignoré.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Candidature créée avec son score"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "404", description = "Étudiant ou offre introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Déjà postulé, offre expirée ou complète "
                    + "(E-409-DOUBLON, E-409-OFFRE-EXPIREE, E-409-OFFRE-COMPLETE)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    public ResponseEntity<Candidature> postuler(@Valid @RequestBody Candidature candidature) {
        Candidature creee = candidatureService.postuler(candidature);
        return ResponseEntity.created(URI.create("/api/candidatures/" + creee.getId())).body(creee);
    }

    @Operation(summary = "Accepter ou refuser une candidature (PATCH)",
            description = "Seule une candidature EN_ATTENTE peut passer à ACCEPTEE ou REFUSEE. La décision est définitive.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut mis à jour"),
            @ApiResponse(responseCode = "400", description = "Statut absent ou inconnu",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "404", description = "Candidature introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Décision déjà prise ou offre complète "
                    + "(E-409-TRANSITION, E-409-OFFRE-COMPLETE)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PatchMapping("/{id}/statut")
    public Candidature decider(@Parameter(description = "Identifiant de la candidature", example = "1", required = true)
                               @PathVariable("id") Long id,
                               @Valid @RequestBody DecisionStatut decision) {
        return candidatureService.changerStatut(id, decision.statut());
    }
}
