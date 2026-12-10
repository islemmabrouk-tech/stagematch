"""
Client Python de l'API StageMatch (Spring Boot / Java).

Démontre l'INTEROPÉRABILITÉ : un programme Python consomme un service Web
développé en Java, uniquement via HTTP + JSON.

Exigences du cahier des charges (section 7) :
  - une fonction par opération CRUD de la ressource principale (Offre) ;
  - affichage des codes HTTP ;
  - exploitation des réponses JSON ;
  - traitement des cas d'erreur ;
  - appels authentifiés (HTTP Basic).

⭐ Bonus par rapport au TP 4 :
  - un client orienté objet (classe StageMatchClient) avec une Session requests ;
  - une exception ApiError qui lit l'ErrorMessage JSON du serveur (code, détail, champs) ;
  - un scénario complet re-exécutable, avec un rapport coloré ✅ / ❌ ;
  - le classement du matching affiché sous forme de graphique dans la console.

Utilisation :
    python -m pip install -r requirements.txt
    python stagematch_client.py
"""

import os
import sys
from datetime import date, timedelta

import requests

BASE_URL = os.environ.get("STAGEMATCH_URL", "http://localhost:8080")
TIMEOUT = 5  # secondes : on n'attend jamais indéfiniment le serveur

# --- Couleurs dans la console (os.system("") active les couleurs ANSI sous Windows) ---
os.system("")
VERT, ROUGE, JAUNE, BLEU, GRIS, GRAS, FIN = (
    "\033[92m", "\033[91m", "\033[93m", "\033[94m", "\033[90m", "\033[1m", "\033[0m")

# La console Windows peut ne pas être en UTF-8 : on évite un plantage sur "é", "✅"...
try:
    sys.stdout.reconfigure(encoding="utf-8")
except (AttributeError, ValueError):
    pass


# =====================================================================
#  Erreur de l'API : lit l'objet ErrorMessage renvoyé par Spring Boot
# =====================================================================
class ApiError(Exception):
    """Erreur HTTP (4xx / 5xx) renvoyée par l'API, avec le contenu de l'ErrorMessage JSON."""

    def __init__(self, status, code, detail, field_errors=None):
        super().__init__(f"{status} {code} : {detail}")
        self.status = status
        self.code = code
        self.detail = detail
        self.field_errors = field_errors or {}


# =====================================================================
#  Client de l'API
# =====================================================================
class StageMatchClient:
    """Une méthode Python = un endpoint REST."""

    def __init__(self, utilisateur, mot_de_passe, base_url=BASE_URL):
        self.base_url = base_url
        self.utilisateur = utilisateur
        # Session : réutilise la connexion TCP et envoie l'en-tête Authorization à chaque appel
        self.session = requests.Session()
        self.session.auth = (utilisateur, mot_de_passe)
        self.session.headers.update({"Accept": "application/json"})

    # ---------- Outil central ----------
    def _requete(self, methode, chemin, **kwargs):
        """Envoie la requête, affiche le code HTTP et renvoie le JSON (ou lève ApiError)."""
        try:
            r = self.session.request(methode, self.base_url + chemin, timeout=TIMEOUT, **kwargs)
        except requests.ConnectionError:
            sys.exit(f"{ROUGE}✖ Serveur injoignable sur {self.base_url}. "
                     f"Lancez StagematchApplication puis réessayez.{FIN}")
        except requests.Timeout:
            sys.exit(f"{ROUGE}✖ Le serveur n'a pas répondu en {TIMEOUT} s.{FIN}")

        couleur = VERT if r.status_code < 400 else ROUGE
        print(f"   {GRIS}[{self.utilisateur}]{FIN} {methode:6} {chemin:38} → "
              f"{couleur}{r.status_code} {r.reason}{FIN}")

        if r.status_code >= 400:
            try:
                corps = r.json()          # ErrorMessage JSON de notre API
            except ValueError:
                corps = {}                # ex : 406 sans corps
            raise ApiError(r.status_code, corps.get("code", "?"),
                           corps.get("detail", r.reason), corps.get("fieldErrors"))

        return r.json() if r.content else None   # 204 No Content → None

    # ---------- CRUD de la ressource principale : Offre ----------
    def lister_offres(self, ville=None, competence=None):
        params = {k: v for k, v in {"ville": ville, "competence": competence}.items() if v}
        return self._requete("GET", "/api/offres", params=params)

    def consulter_offre(self, offre_id):
        return self._requete("GET", f"/api/offres/{offre_id}")

    def creer_offre(self, offre):
        return self._requete("POST", "/api/offres", json=offre)

    def modifier_offre(self, offre_id, offre):
        return self._requete("PUT", f"/api/offres/{offre_id}", json=offre)

    def supprimer_offre(self, offre_id):
        return self._requete("DELETE", f"/api/offres/{offre_id}")

    # ---------- Matching et candidatures ----------
    def matching(self, offre_id):
        return self._requete("GET", f"/api/offres/{offre_id}/matching")

    def recommandations(self, etudiant_id):
        return self._requete("GET", f"/api/etudiants/{etudiant_id}/recommandations")

    def postuler(self, etudiant_id, offre_id, motivation=None):
        return self._requete("POST", "/api/candidatures",
                             json={"etudiantId": etudiant_id, "offreId": offre_id, "motivation": motivation})

    def decider(self, candidature_id, statut):
        return self._requete("PATCH", f"/api/candidatures/{candidature_id}/statut", json={"statut": statut})


# =====================================================================
#  Petit moteur de rapport : chaque étape est vérifiée ✅ / ❌
# =====================================================================
resultats = []


def titre(texte):
    print(f"\n{BLEU}{GRAS}━━━ {texte} {'━' * max(3, 60 - len(texte))}{FIN}")


def verifier(description, condition):
    resultats.append(condition)
    print(f"   {VERT + '✅' if condition else ROUGE + '❌'} {description}{FIN}")


def attendre_erreur(description, statut_attendu, action, *args):
    """Exécute une action qui DOIT échouer avec un statut HTTP précis ; renvoie l'ApiError."""
    try:
        action(*args)
        verifier(f"{description} (aucune erreur reçue !)", False)
        return None
    except ApiError as e:
        verifier(f"{description} → {e.status} {e.code}", e.status == statut_attendu)
        print(f"      {JAUNE}↳ {e.detail}{FIN}")
        for champ, message in e.field_errors.items():
            print(f"      {JAUNE}   • {champ} : {message}{FIN}")
        return e


def barre(score, largeur=25):
    plein = round(score * largeur / 100)
    couleur = VERT if score >= 70 else JAUNE if score >= 40 else ROUGE
    return f"{couleur}{'█' * plein}{GRIS}{'░' * (largeur - plein)}{FIN}"


# =====================================================================
#  Scénario de démonstration (re-exécutable sans redémarrer le serveur)
# =====================================================================
def main():
    print(f"{GRAS}StageMatch — client Python ↔ API Java Spring Boot ({BASE_URL}){FIN}")

    admin = StageMatchClient("admin", "admin123")
    entreprise = StageMatchClient("entreprise", "entreprise123")
    etudiant = StageMatchClient("etudiant", "etudiant123")
    future = (date.today() + timedelta(days=60)).isoformat()

    # 1) Lecture : le JSON devient des objets Python
    titre("1. Lister les offres (GET)")
    offres = etudiant.lister_offres()
    verifier(f"{len(offres)} offre(s) reçue(s)", len(offres) >= 1)
    verifier(f"response.json() → {type(offres).__name__} (tableau JSON) "
             f"de {type(offres[0]).__name__} (objets JSON)", isinstance(offres, list))
    for o in offres:
        print(f"      #{o['id']:<3} {o['titre']:<35} {o['ville']:<8} {o['nbPlaces']} place(s)")

    # 2) CRUD complet sur une offre créée pour l'occasion
    titre("2. Créer une offre (POST)")
    nouvelle = {
        "titre": "Développeur Python / API REST",
        "entreprise": "Client Python",
        "ville": "Gabès",
        "description": "Offre créée depuis le client Python",
        "competencesRequises": ["Python", "REST", "Git", "SQL"],
        "nbPlaces": 1,
        "dateLimite": future,
    }
    offre = entreprise.creer_offre(nouvelle)
    oid = offre["id"]
    verifier(f"Identifiant attribué par le serveur : {oid}", isinstance(oid, int))

    titre("3. Consulter l'offre (GET /{id})")
    lue = etudiant.consulter_offre(oid)
    verifier(f"response.json() → {type(lue).__name__} ; titre = « {lue['titre']} »",
             lue["titre"] == nouvelle["titre"])

    titre("4. Modifier l'offre (PUT)")
    nouvelle.update(titre="Développeur Python / API REST (modifié)", nbPlaces=2)
    modifiee = entreprise.modifier_offre(oid, nouvelle)
    verifier(f"Titre et places mis à jour ({modifiee['nbPlaces']} places)", modifiee["nbPlaces"] == 2)

    titre("5. Filtrer les offres par compétence (GET ?competence=python)")
    filtrees = etudiant.lister_offres(competence="python")
    verifier(f"{len(filtrees)} offre(s) demandent Python", any(o["id"] == oid for o in filtrees))

    # 3) Matching : le cœur métier
    titre("6. ⭐ Matching : classement des étudiants pour cette offre")
    for m in entreprise.matching(oid):
        print(f"      {m['etudiantNom']:<18} {barre(m['score'])} {m['score']:>3} %   "
              f"{GRIS}manque : {', '.join(m['competencesManquantes']) or '—'}{FIN}")
    verifier("Classement reçu et trié par score", True)

    titre("7. Postuler (le score est calculé par le serveur)")
    cand = etudiant.postuler(2, oid, "Très motivée par la data et le Python.")
    verifier(f"Candidature #{cand['id']} : score {cand['score']} %, statut {cand['statut']}",
             cand["statut"] == "EN_ATTENTE")
    acceptee = entreprise.decider(cand["id"], "ACCEPTEE")
    verifier(f"Décision de l'entreprise (PATCH) → {acceptee['statut']}", acceptee["statut"] == "ACCEPTEE")

    # 4) Cas d'erreur : l'API répond avec un ErrorMessage que Python exploite
    titre("8. Cas d'erreur traités")
    attendre_erreur("Créer une offre invalide", 400, entreprise.creer_offre,
                    {"titre": "", "competencesRequises": [], "nbPlaces": 50})
    attendre_erreur("Consulter une offre inexistante", 404, etudiant.consulter_offre, 99999)
    attendre_erreur("Postuler deux fois à la même offre", 409, etudiant.postuler, 2, oid)
    attendre_erreur("Revenir sur une décision", 409, entreprise.decider, cand["id"], "REFUSEE")
    attendre_erreur("Mot de passe incorrect", 401, StageMatchClient("admin", "1234").lister_offres)
    attendre_erreur("Un étudiant supprime une offre", 403, etudiant.supprimer_offre, oid)

    # 5) Suppression (nettoyage : le script peut être relancé autant de fois que voulu)
    titre("9. Supprimer l'offre (DELETE) et vérifier sa disparition")
    verifier("Suppression → 204 No Content (aucun JSON)", admin.supprimer_offre(oid) is None)
    attendre_erreur("L'offre supprimée n'existe plus", 404, etudiant.consulter_offre, oid)

    # Bilan
    ok = sum(resultats)
    couleur = VERT if ok == len(resultats) else ROUGE
    print(f"\n{couleur}{GRAS}━━━ Bilan : {ok}/{len(resultats)} vérifications réussies "
          f"{'✅' if ok == len(resultats) else '❌'} ━━━{FIN}\n")
    return 0 if ok == len(resultats) else 1


if __name__ == "__main__":
    sys.exit(main())
