package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.Offre;
import com.isimg.stagematch.service.CandidatureService;
import com.isimg.stagematch.service.OffreService;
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
public class OffreController {

    private final OffreService offreService;
    private final CandidatureService candidatureService;

    public OffreController(OffreService offreService, CandidatureService candidatureService) {
        this.offreService = offreService;
        this.candidatureService = candidatureService;
    }

    /** GET /api/offres?ville=Gabès&competence=Java → 200 */
    @GetMapping
    public List<Offre> lister(@RequestParam(name = "ville", required = false) String ville,
                              @RequestParam(name = "competence", required = false) String competence) {
        return offreService.lister(ville, competence);
    }

    /** GET /api/offres/{id} → 200 ou 404 */
    @GetMapping("/{id}")
    public Offre consulter(@PathVariable("id") Long id) {
        return offreService.trouver(id);
    }

    /** POST /api/offres → 201 + Location, ou 400 si données invalides */
    @PostMapping
    public ResponseEntity<Offre> creer(@Valid @RequestBody Offre offre) {
        Offre creee = offreService.creer(offre);
        return ResponseEntity.created(URI.create("/api/offres/" + creee.getId())).body(creee);
    }

    /** PUT /api/offres/{id} → 200, 400, 404 ou 409 (places déjà attribuées) */
    @PutMapping("/{id}")
    public Offre modifier(@PathVariable("id") Long id, @Valid @RequestBody Offre offre) {
        offreService.trouver(id); // 404 d'abord si l'offre n'existe pas
        candidatureService.verifierNbPlaces(id, offre.getNbPlaces());
        return offreService.modifier(id, offre);
    }

    /** DELETE /api/offres/{id} → 204 ou 404 (corrige le défaut du TP 4) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable("id") Long id) {
        offreService.supprimer(id);
        candidatureService.supprimerCandidaturesDeLOffre(id); // suppression en cascade
        return ResponseEntity.noContent().build();
    }

    /** ⭐ GET /api/offres/{id}/matching → classement des étudiants pour cette offre */
    @GetMapping("/{id}/matching")
    public List<MatchingResult> matching(@PathVariable("id") Long id) {
        return candidatureService.matchingPourOffre(id);
    }
}
