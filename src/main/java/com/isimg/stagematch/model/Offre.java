package com.isimg.stagematch.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Offre de stage publiée par une entreprise.
 * Ressource principale de l'API (CRUD complet).
 *
 * ⭐ BONUS par rapport au TP 4 : les règles de validation sont déclarées
 * directement sur les attributs (Bean Validation) au lieu de "if" dans le contrôleur.
 */
@Schema(description = "Offre de stage publiée par une entreprise")
public class Offre {

    /** Identifiant unique, attribué par le serveur (jamais par le client). */
    @Schema(description = "Identifiant attribué par le serveur", example = "1", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @NotBlank(message = "Le titre est obligatoire")
    @Size(min = 3, max = 100, message = "Le titre doit contenir entre 3 et 100 caractères")
    @Schema(example = "Développeur Backend Spring Boot")
    private String titre;

    @NotBlank(message = "Le nom de l'entreprise est obligatoire")
    @Size(max = 100, message = "Le nom de l'entreprise ne doit pas dépasser 100 caractères")
    @Schema(example = "TechSud Gabès")
    private String entreprise;

    @NotBlank(message = "La ville est obligatoire")
    @Schema(example = "Gabès")
    private String ville;

    @Size(max = 1000, message = "La description ne doit pas dépasser 1000 caractères")
    @Schema(example = "Développement d'API REST pour une plateforme logistique.")
    private String description;

    @NotEmpty(message = "Au moins une compétence requise doit être indiquée")
    @Size(max = 15, message = "15 compétences maximum")
    @Schema(description = "Compétences requises (doublons fusionnés automatiquement)", example = "[\"Java\", \"Spring Boot\", \"REST\", \"Git\"]")
    private List<@NotBlank(message = "Une compétence ne peut pas être vide") String> competencesRequises = new ArrayList<>();

    @NotNull(message = "Le nombre de places est obligatoire")
    @Min(value = 1, message = "Il faut au moins 1 place")
    @Max(value = 10, message = "10 places maximum par offre")
    @Schema(example = "2", minimum = "1", maximum = "10")
    private Integer nbPlaces;

    @NotNull(message = "La date limite est obligatoire")
    @FutureOrPresent(message = "La date limite ne peut pas être dans le passé")
    @Schema(description = "Format AAAA-MM-JJ, aujourd'hui ou plus tard", example = "2027-03-31")
    private LocalDate dateLimite;

    // ---------- Constructeurs ----------

    /** Constructeur vide : obligatoire pour que Jackson convertisse le JSON en objet. */
    // ⭐ @JsonCreator : Jackson 3 (Spring Boot 4) utilise ce constructeur vide + les setters,
    // et non le constructeur à plusieurs paramètres (sinon un champ absent provoquait une erreur JSON).
    @JsonCreator
    public Offre() {
    }

    public Offre(String titre, String entreprise, String ville, String description,
                 List<String> competencesRequises, Integer nbPlaces, LocalDate dateLimite) {
        this.titre = titre;
        this.entreprise = entreprise;
        this.ville = ville;
        this.description = description;
        this.competencesRequises = competencesRequises == null ? new ArrayList<>() : new ArrayList<>(competencesRequises);
        this.nbPlaces = nbPlaces;
        this.dateLimite = dateLimite;
    }

    // ---------- Getters / Setters ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }

    public String getEntreprise() { return entreprise; }
    public void setEntreprise(String entreprise) { this.entreprise = entreprise; }

    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getCompetencesRequises() { return competencesRequises; }
    public void setCompetencesRequises(List<String> competencesRequises) {
        this.competencesRequises = competencesRequises;
    }

    public Integer getNbPlaces() { return nbPlaces; }
    public void setNbPlaces(Integer nbPlaces) { this.nbPlaces = nbPlaces; }

    public LocalDate getDateLimite() { return dateLimite; }
    public void setDateLimite(LocalDate dateLimite) { this.dateLimite = dateLimite; }
}