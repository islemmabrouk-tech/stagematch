package com.isimg.stagematch.model;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Format UNIQUE de toutes les réponses d'erreur de l'API.
 *
 * Exemple de réponse :
 * {
 *   "status": 400,
 *   "code": "E-400-VALIDATION",
 *   "detail": "Les données envoyées sont invalides",
 *   "path": "/api/offres",
 *   "timestamp": "2026-12-10T19:10:00",
 *   "fieldErrors": { "titre": "Le titre est obligatoire" }
 * }
 *
 * ⭐ BONUS par rapport au TP 4 :
 *  - le TP n'avait que "code" et "detail" ;
 *  - ici on ajoute le statut HTTP, le chemin, l'horodatage
 *    et le détail de CHAQUE champ invalide.
 */
// ⭐ BONUS : "fieldErrors" n'apparaît dans le JSON que s'il n'est pas null
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorMessage {

    private int status;
    private String code;
    private String detail;
    private String path;
    private LocalDateTime timestamp;
    private Map<String, String> fieldErrors;

    // ---------- Constructeurs ----------

    /** Constructeur vide : obligatoire pour Jackson. */
    public ErrorMessage() {
        this.timestamp = LocalDateTime.now();
    }

    /** Erreur simple (ex : 404, 409). */
    public ErrorMessage(int status, String code, String detail, String path) {
        this.status = status;
        this.code = code;
        this.detail = detail;
        this.path = path;
        this.timestamp = LocalDateTime.now();
    }

    /** Erreur de validation avec le détail champ par champ (ex : 400). */
    public ErrorMessage(int status, String code, String detail, String path,
                        Map<String, String> fieldErrors) {
        this(status, code, detail, path);
        this.fieldErrors = fieldErrors;
    }

    // ---------- Getters / Setters ----------

    public int getStatus() { return status; }
    public void setStatus(int status) { this.status = status; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }

    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public void setFieldErrors(Map<String, String> fieldErrors) { this.fieldErrors = fieldErrors; }
}