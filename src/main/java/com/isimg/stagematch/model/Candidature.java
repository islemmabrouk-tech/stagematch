package com.isimg.stagematch.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Candidature d'un étudiant à une offre de stage.
 * Fait le lien entre un Etudiant et une Offre.
 *
 * Le client envoie seulement : etudiantId, offreId (et une motivation facultative).
 * Le serveur calcule et remplit lui-même : id, score, statut, dateCandidature.
 */
@Schema(description = "Candidature d'un étudiant à une offre (score, statut et date calculés par le serveur)")
public class Candidature {

    // ⭐ BONUS : READ_ONLY = champ calculé par le serveur.
    // Le client ne peut pas l'imposer (ex : envoyer "score": 100 pour tricher),
    // et Swagger l'affichera comme "lecture seule".
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long id;

    @NotNull(message = "L'identifiant de l'étudiant est obligatoire")
    @Positive(message = "L'identifiant de l'étudiant doit être positif")
    @Schema(example = "1")
    private Long etudiantId;

    @NotNull(message = "L'identifiant de l'offre est obligatoire")
    @Positive(message = "L'identifiant de l'offre doit être positif")
    @Schema(example = "1")
    private Long offreId;

    @Size(max = 500, message = "La motivation ne doit pas dépasser 500 caractères")
    @Schema(example = "Passionné par le développement backend.")
    private String motivation;

    /** Score de compatibilité (0 à 100), calculé automatiquement par l'algorithme de matching. */
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Integer score;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private StatutCandidature statut = StatutCandidature.EN_ATTENTE;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDate dateCandidature;

    // ---------- Constructeurs ----------

    /** Constructeur vide : obligatoire pour Jackson. */
    // ⭐ @JsonCreator : Jackson 3 (Spring Boot 4) utilise ce constructeur vide + les setters,
    // et non le constructeur à plusieurs paramètres (sinon un champ absent provoquait une erreur JSON).
    @JsonCreator
    public Candidature() {
    }

    public Candidature(Long etudiantId, Long offreId, String motivation) {
        this.etudiantId = etudiantId;
        this.offreId = offreId;
        this.motivation = motivation;
    }

    // ---------- Getters / Setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEtudiantId() { return etudiantId; }
    public void setEtudiantId(Long etudiantId) { this.etudiantId = etudiantId; }

    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }

    public String getMotivation() { return motivation; }
    public void setMotivation(String motivation) { this.motivation = motivation; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public StatutCandidature getStatut() { return statut; }
    public void setStatut(StatutCandidature statut) { this.statut = statut; }

    public LocalDate getDateCandidature() { return dateCandidature; }
    public void setDateCandidature(LocalDate dateCandidature) { this.dateCandidature = dateCandidature; }
}