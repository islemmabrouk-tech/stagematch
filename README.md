# 🎓 StageMatch — Service Web RESTful de mise en relation étudiants / offres de stage

> Projet d'évaluation du module **SOA et Services Web** — LSIM3, ISIM Gabès (A.U. 2026/2027)
> Réalisé par **Islem Mabrouk** — basé sur le TP 4 (API REST avec Spring Boot)

![Java](https://img.shields.io/badge/Java-21-orange) ![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.3-brightgreen) ![OpenAPI](https://img.shields.io/badge/OpenAPI-3.1-blue) ![Tests](https://img.shields.io/badge/tests-31%20JUnit%20%2B%2039%20Postman-success)

---

## 1. Présentation du projet

### Titre et domaine
**StageMatch** — domaine **Éducation / Emploi** : publication d'offres de stage et mise en relation avec les étudiants.

### Problématique
Les étudiants cherchent leur stage (PFE) dans des annonces dispersées (réseaux sociaux, e-mails), et les entreprises reçoivent beaucoup de candidatures qui ne correspondent pas aux compétences demandées.
**StageMatch** centralise les offres et les profils, et **calcule automatiquement la compatibilité** entre un étudiant et une offre.

### Utilisateurs et systèmes consommateurs
| Acteur | Rôle API | Droits principaux |
|---|---|---|
| Étudiant | `ETUDIANT` | consulter les offres, postuler, voir ses recommandations |
| Entreprise | `ENTREPRISE` | publier/modifier des offres, voir le matching, accepter/refuser |
| Administrateur | `ADMIN` | tous les droits (suppressions, gestion des étudiants) |
| Autres programmes | — | client Python, futur site web ou application mobile (interopérabilité JSON) |

### Ressources métier
| Ressource | Attributs |
|---|---|
| **Offre** *(ressource principale, CRUD complet)* | `id`, `titre`, `entreprise`, `ville`, `description`, `competencesRequises[]`, `nbPlaces`, `dateLimite` |
| **Etudiant** | `id`, `nom`, `email` (unique), `specialite`, `competences[]` |
| **Candidature** | `id`, `etudiantId`, `offreId`, `motivation`, `score` *(calculé)*, `statut` (`EN_ATTENTE` → `ACCEPTEE` / `REFUSEE`), `dateCandidature` |

### ⭐ Algorithme de matching
```
score = (compétences communes / compétences requises) × 100
```
Comparaison insensible aux majuscules et aux espaces (`" JAVA "` = `"java"`), doublons ignorés.
Exemple : offre `[Java, Spring Boot, REST, Git]`, étudiant `[Java, Python, Spring Boot, Git]` → **75 %**, compétence manquante : `REST`.

---

## 2. Endpoints REST

| Méthode | URL | Rôle(s) | Description | Codes |
|---|---|---|---|---|
| GET | `/api/offres?ville=&competence=` | tous | Lister (filtres facultatifs) | 200 |
| GET | `/api/offres/{id}` | tous | Consulter | 200, 404 |
| POST | `/api/offres` | ENTREPRISE, ADMIN | Créer (id attribué par le serveur, en-tête `Location`) | 201, 400 |
| PUT | `/api/offres/{id}` | ENTREPRISE, ADMIN | Modifier | 200, 400, 404, 409 |
| DELETE | `/api/offres/{id}` | ADMIN | Supprimer (+ candidatures en cascade) | 204, 404 |
| GET | `/api/offres/{id}/matching` | ENTREPRISE, ADMIN | ⭐ Classement des étudiants | 200, 404 |
| GET | `/api/etudiants` · `/{id}` | tous | Lister / consulter | 200, 404 |
| POST · PUT · DELETE | `/api/etudiants/...` | ADMIN | Gérer les étudiants | 201, 200, 204, 400, 404, 409 |
| GET | `/api/etudiants/{id}/recommandations` | ETUDIANT, ADMIN | ⭐ Offres recommandées | 200, 404 |
| GET | `/api/candidatures?offreId=&etudiantId=&statut=` | tous | Lister (filtres) | 200, 400 |
| POST | `/api/candidatures` | ETUDIANT, ADMIN | Postuler (score calculé) | 201, 400, 404, 409 |
| PATCH | `/api/candidatures/{id}/statut` | ENTREPRISE, ADMIN | Accepter / refuser | 200, 400, 404, 409 |

### Règles métier (409 Conflict)
| Code | Règle |
|---|---|
| `E-409-EMAIL` | l'email d'un étudiant est unique (insensible à la casse) |
| `E-409-DOUBLON` | un étudiant ne postule qu'une fois à une offre |
| `E-409-OFFRE-EXPIREE` | impossible de postuler après la date limite |
| `E-409-OFFRE-COMPLETE` | impossible de postuler / d'accepter quand toutes les places sont prises |
| `E-409-TRANSITION` | une décision (ACCEPTEE / REFUSEE) est définitive |
| `E-409-PLACES` | `nbPlaces` ne peut pas descendre sous le nombre de candidats acceptés |

### Format unique des erreurs
Toutes les erreurs (400, 401, 403, 404, 405, 409, 415, 500) renvoient le même objet :
```json
{
  "status" : 400,
  "code" : "E-400-VALIDATION",
  "detail" : "Les données envoyées sont invalides (2 erreur(s))",
  "path" : "/api/offres",
  "timestamp" : "2026-12-10T20:30:00",
  "fieldErrors" : { "titre" : "Le titre est obligatoire", "nbPlaces" : "10 places maximum par offre" }
}
```

---

## 3. Architecture

```
src/main/java/com/isimg/stagematch/
├── StagematchApplication.java     point d'entrée (+ affichage des URLs au démarrage)
├── config/        OpenApiConfig (Swagger), SecurityConfig (Basic Auth, BCrypt, rôles)
├── controller/    OffreController, EtudiantController, CandidatureController
├── service/       OffreService, EtudiantService, CandidatureService, MatchingService
├── model/         Offre, Etudiant, Candidature, StatutCandidature, ErrorMessage
├── dto/           MatchingResult (record), DecisionStatut (record)
└── exception/     MetierException → RessourceIntrouvable (404) / Conflit (409), GlobalExceptionHandler
src/test/java/...  31 tests JUnit 5 (matching, offres, étudiants, candidatures)
postman/           collection Postman (39 requêtes avec assertions automatiques)
python-client/     client Python (requests)
docs/captures/     captures d'écran des tests
```

**Technologies** : Java 21 · Maven · Spring Boot 4.1.3 (Spring Web MVC, Validation, Security) · Springdoc OpenAPI 3.1.1 · Postman · Python 3 + Requests.
Stockage en mémoire (`ConcurrentHashMap`), données réinitialisées au redémarrage.

---

## 4. Lancer le projet

### Prérequis
- JDK 21 (`java -version`) — le Maven Wrapper (`mvnw`) est fourni, aucune installation de Maven nécessaire.
- Python 3.10+ avec `requests` pour le client.

### Démarrer l'API
```bash
mvnw.cmd spring-boot:run        # Windows
./mvnw spring-boot:run          # Linux / macOS
```
| URL | Description |
|---|---|
| http://localhost:8080/api/offres | API (authentification requise) |
| http://localhost:8080/swagger-ui.html | Documentation interactive (publique) |
| http://localhost:8080/v3/api-docs | Contrat OpenAPI JSON (public) |

### Comptes de test (HTTP Basic)
| Utilisateur | Mot de passe | Rôle |
|---|---|---|
| `etudiant` | `etudiant123` | ETUDIANT |
| `entreprise` | `entreprise123` | ENTREPRISE |
| `admin` | `admin123` | ADMIN |

> ⚠️ Comptes en mémoire pour un usage local et pédagogique. Les mots de passe sont **hachés avec BCrypt** ; en production il faudrait une base d'utilisateurs, des secrets hors du code et **HTTPS** (Basic Auth n'encode qu'en Base64).

---

## 5. Tests

| Type | Commande / outil | Résultat |
|---|---|---|
| Tests unitaires JUnit 5 | `mvnw.cmd test` | **31 tests** ✅ |
| Collection Postman | importer `postman/StageMatch.postman_collection.json` → *Run collection* | **39 requêtes** (CRUD, erreurs, règles métier, sécurité) ✅ |
| Client Python | `cd python-client` puis `python stagematch_client.py` | **17/17 vérifications** ✅ |
| Swagger UI | *Authorize* 🔒 puis *Try it out* | création (201) et consultation (200) ✅ |

> Redémarrer le serveur avant d'exécuter toute la collection Postman (stockage en mémoire).

---

## 6. ⭐ Améliorations par rapport au TP 4

| TP 4 (tâches) | StageMatch |
|---|---|
| 1 ressource, 2 attributs | 3 ressources liées, algorithme de matching, recommandations |
| Validation par `if` dans le contrôleur (titre seulement) | Bean Validation (`@NotBlank`, `@Email`, `@FutureOrPresent`, `@Max`…) + règles métier 409 |
| Pas de `GET /{id}` | `GET /{id}`, filtres, `PATCH` pour la décision, en-tête `Location` |
| `DELETE` sur un id inexistant → 204 | → **404** |
| JSON mal formé, 401 : hors `ErrorMessage` | **toutes** les erreurs au format `ErrorMessage` (+ détail par champ) |
| `ArrayList` + `int` (non thread-safe) | `ConcurrentHashMap` + `AtomicLong` + `synchronized` sur les règles critiques |
| 1 utilisateur, mot de passe `{noop}` en clair | 3 rôles (401 / 403), mots de passe **BCrypt**, API *stateless* |
| Aucun test automatisé | 31 tests JUnit + 39 tests Postman + 17 vérifications Python |
| Spring Boot 3 / Jackson 2 | Spring Boot 4 / Jackson 3 (adaptation `@JsonCreator`) |
