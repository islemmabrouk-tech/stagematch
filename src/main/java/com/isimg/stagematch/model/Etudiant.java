package com.isimg.stagematch.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/**
 * Étudiant inscrit sur la plateforme, avec ses compétences.
 * Les compétences sont comparées à celles des offres par l'algorithme de matching.
 */
@Schema(description = "Étudiant inscrit sur la plateforme")
public class Etudiant {

    /** Identifiant unique, attribué par le serveur. */
    @Schema(description = "Identifiant attribué par le serveur", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(min = 2, max = 80, message = "Le nom doit contenir entre 2 et 80 caractères")
    @Schema(example = "Sami Jlassi")
    private String nom;

    // ⭐ BONUS : validation du format de l'email (ex : "islem@" est refusé)
    @NotBlank(message = "L'email est obligatoire")
    @Email(message = "Le format de l'email est invalide")
    @Schema(description = "Unique, enregistré en minuscules", example = "sami.jlassi@isimg.tn")
    private String email;

    @NotBlank(message = "La spécialité est obligatoire")
    @Schema(example = "LSIM")
    private String specialite;

    @NotEmpty(message = "L'étudiant doit déclarer au moins une compétence")
    @Size(max = 20, message = "20 compétences maximum")
    @Schema(example = "[\"Java\", \"Spring Boot\", \"Git\"]")
    private List<@NotBlank(message = "Une compétence ne peut pas être vide") String> competences = new ArrayList<>();

    // ---------- Constructeurs ----------

    /** Constructeur vide : obligatoire pour Jackson. */
    // ⭐ @JsonCreator : Jackson 3 (Spring Boot 4) utilise ce constructeur vide + les setters,
    // et non le constructeur à plusieurs paramètres (sinon un champ absent provoquait une erreur JSON).
    @JsonCreator
    public Etudiant() {
    }

    public Etudiant(String nom, String email, String specialite, List<String> competences) {
        this.nom = nom;
        this.email = email;
        this.specialite = specialite;
        this.competences = competences == null ? new ArrayList<>() : new ArrayList<>(competences);
    }

    // ---------- Getters / Setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }

    public List<String> getCompetences() { return competences; }
    public void setCompetences(List<String> competences) { this.competences = competences; }
}