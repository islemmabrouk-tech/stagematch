package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.DecisionStatut;
import com.isimg.stagematch.model.Candidature;
import com.isimg.stagematch.model.StatutCandidature;
import com.isimg.stagematch.service.CandidatureService;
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
public class CandidatureController {

    private final CandidatureService candidatureService;

    public CandidatureController(CandidatureService candidatureService) {
        this.candidatureService = candidatureService;
    }

    /** GET /api/candidatures?offreId=1&etudiantId=2&statut=EN_ATTENTE → 200 (filtres facultatifs) */
    @GetMapping
    public List<Candidature> lister(@RequestParam(name = "offreId", required = false) Long offreId,
                                    @RequestParam(name = "etudiantId", required = false) Long etudiantId,
                                    @RequestParam(name = "statut", required = false) StatutCandidature statut) {
        return candidatureService.lister(offreId, etudiantId, statut);
    }

    /** GET /api/candidatures/{id} → 200 ou 404 */
    @GetMapping("/{id}")
    public Candidature consulter(@PathVariable("id") Long id) {
        return candidatureService.trouver(id);
    }

    /** POST /api/candidatures → 201 (score calculé automatiquement), 400, 404 ou 409 */
    @PostMapping
    public ResponseEntity<Candidature> postuler(@Valid @RequestBody Candidature candidature) {
        Candidature creee = candidatureService.postuler(candidature);
        return ResponseEntity.created(URI.create("/api/candidatures/" + creee.getId())).body(creee);
    }

    /** PATCH /api/candidatures/{id}/statut  { "statut": "ACCEPTEE" } → 200, 400, 404 ou 409 */
    @PatchMapping("/{id}/statut")
    public Candidature decider(@PathVariable("id") Long id, @Valid @RequestBody DecisionStatut decision) {
        return candidatureService.changerStatut(id, decision.statut());
    }
}
