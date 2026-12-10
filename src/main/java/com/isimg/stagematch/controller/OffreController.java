package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.ErrorMessage;
import com.isimg.stagematch.model.Offre;
import com.isimg.stagematch.service.CandidatureService;
import com.isimg.stagematch.service.OffreService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

/**
 * Endpoints REST des offres de stage : /api/offres
 *
 * ⭐ Comparé au TaskController du TP 4 :
 *  - @Valid déclenche la validation automatique (plus de "if" manuels) ;
 *  - aucune gestion d'erreur ici : le GlobalExceptionHandler s'en charge ;
 *  - POST renvoie 201 + en-tête Location (URL de la ressource créée) ;
 *  - ajout de GET /{id} (exigé par le cahier des charges) et des filtres.
 */
@RestController
@RequestMapping("/api/offres")
@Tag(name = "Offres")
public class OffreController {

    private final OffreService offreService;
    private final CandidatureService candidatureService;

    public OffreController(OffreService offreService, CandidatureService candidatureService) {
        this.offreService = offreService;
        this.candidatureService = candidatureService;
    }

    @Operation(summary = "Lister les offres",
            description = "Renvoie toutes les offres, avec filtres facultatifs par ville et par compétence "
                    + "(insensibles aux majuscules et aux espaces).")
    @ApiResponse(responseCode = "200", description = "Liste récupérée avec succès")
    @GetMapping
    public List<Offre> lister(
            @Parameter(description = "Filtrer par ville", example = "Gabès")
            @RequestParam(name = "ville", required = false) String ville,
            @Parameter(description = "Filtrer par compétence requise", example = "Java")
            @RequestParam(name = "competence", required = false) String competence) {
        return offreService.lister(ville, competence);
    }

    @Operation(summary = "Consulter une offre")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Offre trouvée"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable (E-404-OFFRE)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}")
    public Offre consulter(@Parameter(description = "Identifiant de l'offre", example = "1", required = true)
                           @PathVariable("id") Long id) {
        return offreService.trouver(id);
    }

    @Operation(summary = "Créer une offre",
            description = "L'identifiant est attribué par le serveur. Les compétences en double sont fusionnées.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Offre créée (en-tête Location = URL de l'offre)"),
            @ApiResponse(responseCode = "400", description = "Données invalides (E-400-VALIDATION) ou JSON mal formé (E-400-JSON)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PostMapping
    public ResponseEntity<Offre> creer(@Valid @RequestBody Offre offre) {
        Offre creee = offreService.creer(offre);
        return ResponseEntity.created(URI.create("/api/offres/" + creee.getId())).body(creee);
    }

    @Operation(summary = "Modifier une offre",
            description = "Le nombre de places ne peut pas descendre sous le nombre de candidats déjà acceptés.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Offre modifiée"),
            @ApiResponse(responseCode = "400", description = "Données invalides",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "404", description = "Offre introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class))),
            @ApiResponse(responseCode = "409", description = "Places déjà attribuées (E-409-PLACES)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @PutMapping("/{id}")
    public Offre modifier(@Parameter(description = "Identifiant de l'offre", example = "1", required = true)
                          @PathVariable("id") Long id,
                          @Valid @RequestBody Offre offre) {
        offreService.trouver(id); // 404 d'abord si l'offre n'existe pas
        candidatureService.verifierNbPlaces(id, offre.getNbPlaces());
        return offreService.modifier(id, offre);
    }

    @Operation(summary = "Supprimer une offre",
            description = "Supprime aussi les candidatures liées (suppression en cascade).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Offre supprimée"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable (le TP 4 renvoyait 204 ici)",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@Parameter(description = "Identifiant de l'offre", example = "1", required = true)
                                          @PathVariable("id") Long id) {
        offreService.supprimer(id);
        candidatureService.supprimerCandidaturesDeLOffre(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "⭐ Matching : classer les étudiants pour une offre",
            description = "score = compétences communes / compétences requises × 100. "
                    + "Indique pour chaque étudiant les compétences communes et manquantes.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Classement par score décroissant"),
            @ApiResponse(responseCode = "404", description = "Offre introuvable",
                    content = @Content(schema = @Schema(implementation = ErrorMessage.class)))
    })
    @GetMapping("/{id}/matching")
    public List<MatchingResult> matching(@Parameter(description = "Identifiant de l'offre", example = "1", required = true)
                                         @PathVariable("id") Long id) {
        return candidatureService.matchingPourOffre(id);
    }
}
