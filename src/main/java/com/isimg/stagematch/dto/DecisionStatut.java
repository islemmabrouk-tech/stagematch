package com.isimg.stagematch.dto;

import com.isimg.stagematch.model.StatutCandidature;
import jakarta.validation.constraints.NotNull;

/**
 * Corps de la requête PATCH /api/candidatures/{id}/statut
 * Exemple : { "statut": "ACCEPTEE" }
 */
public record DecisionStatut(
        @NotNull(message = "Le statut est obligatoire (ACCEPTEE ou REFUSEE)")
        StatutCandidature statut
) {
}
