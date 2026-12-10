package com.isimg.stagematch.controller;

import com.isimg.stagematch.dto.MatchingResult;
import com.isimg.stagematch.model.Etudiant;
import com.isimg.stagematch.service.CandidatureService;
import com.isimg.stagematch.service.EtudiantService;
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
public class EtudiantController {

    private final EtudiantService etudiantService;
    private final CandidatureService candidatureService;

    public EtudiantController(EtudiantService etudiantService, CandidatureService candidatureService) {
        this.etudiantService = etudiantService;
        this.candidatureService = candidatureService;
    }

    /** GET /api/etudiants → 200 */
    @GetMapping
    public List<Etudiant> lister() {
        return etudiantService.lister();
    }

    /** GET /api/etudiants/{id} → 200 ou 404 */
    @GetMapping("/{id}")
    public Etudiant consulter(@PathVariable("id") Long id) {
        return etudiantService.trouver(id);
    }

    /** POST /api/etudiants → 201, 400 (données invalides) ou 409 (email déjà utilisé) */
    @PostMapping
    public ResponseEntity<Etudiant> creer(@Valid @RequestBody Etudiant etudiant) {
        Etudiant cree = etudiantService.creer(etudiant);
        return ResponseEntity.created(URI.create("/api/etudiants/" + cree.getId())).body(cree);
    }

    /** PUT /api/etudiants/{id} → 200, 400, 404 ou 409 */
    @PutMapping("/{id}")
    public Etudiant modifier(@PathVariable("id") Long id, @Valid @RequestBody Etudiant etudiant) {
        return etudiantService.modifier(id, etudiant);
    }

    /** DELETE /api/etudiants/{id} → 204 ou 404 (ses candidatures sont supprimées aussi) */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable("id") Long id) {
        etudiantService.supprimer(id);
        candidatureService.supprimerCandidaturesDeLEtudiant(id);
        return ResponseEntity.noContent().build();
    }

    /** ⭐ GET /api/etudiants/{id}/recommandations → offres ouvertes classées pour cet étudiant */
    @GetMapping("/{id}/recommandations")
    public List<MatchingResult> recommandations(@PathVariable("id") Long id) {
        return candidatureService.recommandationsPourEtudiant(id);
    }
}
