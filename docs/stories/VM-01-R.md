# VM-01-R — Reprise du référentiel des antimicrobiens : annulation et correction motivées

Exigences : **EF-19** (DV-2.18), **EF-24** (DV-2.23), **EF-34** (DV-4.8). Module : `pharmacie`. Décision :
[ADR 0057](../adr/0057-reprise-du-referentiel-journalisee-dans-la-transaction.md), qui complète l'[ADR 0041](../adr/0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Une DDD **qui n'a pas encore pris effet** (date d'effet postérieure à aujourd'hui) s'annule avec un motif : elle disparaît de l'historique et des calculs, la même échéance peut être redéfinie ; une DDD déjà en vigueur ne s'annule pas (409 `pharmacie.reprise.deja-en-vigueur`) | `AntimicrobienRepriseTest`, `RepriseControllerTest`, BDD 13 |
| CA-2 | Une DDD **déjà en vigueur** se corrige (quantité, unité ; même voie, même date d'effet) avec un motif : la consommation de sa période se recalcule ; une DDD future ne se corrige pas, elle s'annule (409 `pharmacie.reprise.pas-encore-en-vigueur`) | idem, `JeuReferenceConsommationTest` |
| CA-3 | Un **retrait de surveillance programmé** (fin postérieure à aujourd'hui) s'annule avec un motif : la période redevient en cours ; sans retrait programmé, 409 `pharmacie.reprise.aucun-retrait-programme` | idem |
| CA-4 | Chaque reprise est inscrite au **journal des reprises** (nature, voie, date, avant, après, motif, auteur, instant), lisible paginé (`GET …/antimicrobiens/{id}/reprises`, `pharmacie.lire`) et en ajout seul ; elle est aussi consignée au journal de configuration | `RepriseControllerTest`, `HistoriquePharmacieAjoutSeulTest` |
| CA-5 | Motif de 10 à 500 caractères sans caractère de contrôle (400 `pharmacie.reprise.motif-invalide` sur `motif`) ; DDD inexistante : 404 `pharmacie.ddd.introuvable` ; `If-Match` exigé (428), version dépassée : 409 nommant l'auteur | contrôleur, domaine |
| CA-6 | Permission distincte **`pharmacie.reprendre`** (403 sinon) ; antimicrobien d'un autre tenant : 404 | contrôleur, BDD, pentest |
| CA-7 | La base refuse la suppression d'une DDD, sa réécriture ou l'effacement d'une fin **sans entrée du journal des reprises de la même transaction** désignant la ligne, même pour le propriétaire hors portée plateforme | `HistoriquePharmacieAjoutSeulTest` |
| CA-8 | Écran « Antimicrobiens » : dans la modale de l'antimicrobien, « Annuler » sur une DDD future, « Corriger » sur une DDD en vigueur, « Annuler le retrait » sur un retrait programmé, chacune en modale `<dialog>` avec motif ; historique des reprises ; commandes masquées sans `pharmacie.reprendre` ; fr-CA / en-CA ; axe-core à 0 | Vitest, `vm01r-reprise.spec.ts` |

## 2. Séquence

```mermaid
sequenceDiagram
  participant P as Pharmacienne (pharmacie.reprendre)
  participant API as RepriseAntimicrobienController
  participant G as Gestionnaire de reprise
  participant A as Antimicrobien (domaine)
  participant DB as PostgreSQL (une transaction)
  P->>API: POST …/ddd/annulation (If-Match, voie, effetDu, motif)
  API->>G: commande
  G->>A: annulerDdd(échéance, circonstances)
  A-->>G: Reprise (avant, motif, auteur, instant)
  G->>DB: révision conditionnelle (version lue)
  G->>DB: INSERT reprise_referentiel (pg_current_xact_id)
  G->>DB: DELETE ddd_reference (déclencheur : reprise de la transaction ?)
  API-->>P: 204 + ETag
```

## 3. Contrat
`POST /api/v1/pharmacie/antimicrobiens/{id}/ddd/annulation` `{voie, effetDu, motif}` ·
`POST …/{id}/ddd/correction` `{voie, effetDu, quantite, unite, motif}` · `POST …/{id}/surveillance/retrait/annulation` `{motif}` —
`If-Match` exigé, 204 + `ETag`. `GET …/{id}/reprises?page&taille` : entrées les plus récentes d'abord.

## 4. MCD
`pharmacie.reprise_referentiel` (`locataire_id`, `id`, `antimicrobien_id`, `nature`, `voie`, `date_effet`, `quantite_avant`,
`unite_avant`, `quantite_apres`, `unite_apres`, `fin_avant`, `motif`, `auteur`, `le`, `transaction_id xid8`) ; clé
`(locataire_id, id)`, RLS forcée, `SELECT, INSERT` seulement.

## 5. OWASP
| Risque | Parade |
|---|---|
| A01 contrôle d'accès | permission distincte `pharmacie.reprendre`, refus par défaut, tenant issu du jeton (404 ailleurs) |
| A04 conception | trois reprises bornées par le domaine ; la base exige l'entrée motivée de la même transaction (CA-7) |
| A08 intégrité | journal des reprises en ajout seul ; avant/après conservés ; verrou optimiste |
| A09 journalisation | journal des reprises + journal de configuration ; motif jamais journalisé dans le journal applicatif |
