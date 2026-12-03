# VM-13c — Dépôt des notes signées au dossier de l'usager

Exigences : **EF-14** (DV-2.13 : « … et déposées au dossier de l'usager »), **EF-16** (DV-2.15, métadonnées). Modules :
`intervention`, `audit`, client. Analyse : [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md) ;
décision : [ADR 0060](../adr/0060-depot-des-notes-par-strategie-du-tenant.md). Bâtie **sans réponse à Q-06** : toutes les réponses
plausibles sont servies par une stratégie que le tenant choisit.

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Le tenant choisit sa stratégie (`AUCUN` par défaut, `HL7_MDM` avec hôte, port, TLS, `RECUPERATION`) ; une stratégie inconnue ou HL7 sans hôte ou port est refusée sur son champ ; la désignation du NAM conserve la stratégie ; journalisé comme configuration ; réservé à `intervention.depot.administrer` | `DepotsNotesGestionnairesTest`, `DepotsNotesControllerTest`, BDD 10, Vitest, e2e `vm13c-depots` |
| CA-2 | Seule une note **signée** est déposée : la signature crée le dépôt dans la même unité de travail, avec la stratégie du moment ; la première version déposée est un original, les suivantes des remplacements qui citent la version déposée précédente | `DepotNoteTest`, `DepotsNotesGestionnairesTest` |
| CA-3 | `HL7_MDM` : un passage planifié par tenant envoie au plus 20 dépôts (MDM^T02, puis T10), consigne la divulgation, rend le PDF/A de la version signée, et dépose à l'accusé `AA` ; refus, délai, connexion impossible, hôte hors des réseaux permis ou document trop volumineux : nouvel essai, puis échec après 5 tentatives ; le moteur simulé reçoit le message attendu (TLS compris) | `MessageMdmTest`, `EnvoiMdmMllpAdaptateurTest`, `EnvoiMdmTlsTest`, `DepotsPlanifiesTest`, `DepotsNotesControllerTest` |
| CA-4 | `RECUPERATION` : le système de l'établissement liste les dépôts en attente, récupère le PDF/A (divulgation consignée à son nom) et accuse une seule fois (409 ensuite) ; un dépôt HL7 ne se récupère pas | idem, BDD 10 |
| CA-5 | Un dépôt en échec se rejoue (tentatives remises à zéro) ; un autre statut : 409 ; dépôt d'un autre tenant : 404 | idem |
| CA-6 | L'écran « Dépôt des notes au dossier » (interopérabilité) choisit la stratégie et suit les dépôts (filtre, pagination, rejeu) ; la note dit l'état de son dépôt version par version ; axe-core à 0 dans chaque état | `PageDepotsNotes.test.tsx`, `PageNotesIntervention.test.tsx`, `ecrans.json` |
| CA-7 | Persistance : boîte d'envoi `depot_note` sous RLS forcée, jamais supprimée, seul le suivi se met à jour (droits de colonne) ; contrat exécuté contre la doublure et PostgreSQL | `NotesContrat`, `HistoriqueInterventionAjoutSeulTest` |

## 2. Conception

Voir l'ADR 0060. Port `EnvoiDossierUsager` (adaptateur MLLP confiné à `intervention.infrastructure.dossier.adaptateur` : seul autre
paquet autorisé à ouvrir un socket) ; port `DepotNoteRepository` / `DepotNoteLecture` (Spring Data JPA, verrous de ligne, `SKIP
LOCKED`) ; service `DepotsNotes` (signature + dépôt) ; `AssemblageNotePdf` partagé par l'impression et le dépôt (PDF d'une version
donnée). Réseaux permis : `VINAMEDIC_DEPOTS_RESEAUX_PERMIS` (aucun : aucun envoi).

- **OWASP** : A01 refus par défaut, permissions distinctes (administrer / récupérer) ; A03 aucune donnée saisie dans une requête SQL,
  échappement HL7 ; A05 TLS avec vérification du nom ; A10 SSRF : hôte résolu, toutes ses adresses dans les réseaux permis, connexion
  à l'adresse vérifiée ; A09 divulgation consignée, motifs d'échec codés sans donnée.
- **Écart nommé** : le sexe n'est pas transmis en PID-8 (valeur du catalogue du tenant sans correspondance HL7 assurée ; il est
  imprimé) ; DSQ non retenu (ADR 0060).

## 3. Essais

Domaine (`DepotNoteTest`), application (`DepotsNotesGestionnairesTest`), infrastructure (MDM, réseaux permis, MLLP clair et TLS,
planificateur, contrat sur PostgreSQL, droits), API (`DepotsNotesControllerTest`, 9), BDD `10-notes-evolutives.md` (+5, suite
285/285), Vitest + axe (écran, note, règle, passerelle), e2e `vm13c-depots` (écrite, compilée).
