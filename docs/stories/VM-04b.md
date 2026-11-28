# VM-04b — Robustesse de la réception HL7

| | |
|---|---|
| Critère du Devis | **DV-2.20** (interopérabilité par interfaces HL7) |
| Exigences | **EF-21** (messages reçus, acquittés, rejouables), ENF-07 (intégrité, idempotence MSH-10), ENF-14 (reprise, file rejouable), ENF-21 (journalisation et rétention) |
| Modules | `integration` (réservation, quarantaine, rejeu), `pharmacie` (clé source), `retention` (traces `RECU`), `commun` (dérivation de clés) |
| Origine | contre-revue de VM-04 ([fiche](VM-04.md), [ADR 0042](../adr/0042-administrations-hl7-correspondances-et-quarantaine-rejouable.md)) ; aucune décision structurante nouvelle : l'ADR 0042 est précisé (§ « Précisions VM-04b ») |

## 1. Critères d'acceptation

| # | Critère | Preuve |
|---|---|---|
| C1 | Une première réception refusée pendant qu'une seconde du même MSH-10 est validée `TRAITE` entre ses deux transactions rend `doublon=true`, statut `TRAITE` conservé, aucune quarantaine, aucune notification d'exception. | `ReservationConcurrenteTest` (PostgreSQL, deux fils ordonnés par loquets ; aucune annonce `MessageEnException` observée) |
| C2 | `MessageRepositoryAdaptateur.reserver` exige une transaction englobante (`Propagation.MANDATORY`) : hors unité de travail, il échoue au lieu de valider une trace `RECU`. Une trace `RECU` qui subsisterait malgré tout (arrêt brutal) est purgée avec la catégorie `QUARANTAINE_MESSAGES`. | `IntegrationAdaptateursTest` (contrat enveloppé d'une transaction ; refus hors transaction), `PurgeAdaptateurTest`, `ArchivageAdaptateurTest` (purge et archivage `QUARANTAINE_MESSAGES`, changeset retention 006) |
| R1 | `reserver` pose `lock_timeout` (propriété `vinamedic.integration.reception.attente-verrou-maximale`, 2 s par défaut, bornée) : un doublon concurrent qui attend trop reçoit `integration.message.reception-occupee` — 503 + `Retry-After` en HTTP, ACK AR en MLLP, que la source rejoue — sans trace ni quarantaine, jamais 500. La borne ne vaut que pour la réservation : la valeur précédente de `lock_timeout` est rétablie dès la trace verrouillée, et les écritures suivantes de l'unité de travail gardent leur propre attente. Le pool Hikari est dimensionné explicitement (`application.yml`) et documenté (`sli-slo-sla.md`, fils virtuels MLLP). | `ReservationConcurrenteTest` (refus, attente rétablie), `ReceptionPharmacieControllerTest` (503 + `Retry-After: 2`), `ReceptionTransportTest` (ACK AR) |
| R2 | RXA-2 est numérique (HL7 NM) et la clé source (ORC-3.1 + « - » + RXA-2) tient dans la colonne (60) : sinon quarantaine **non rejouable** à motif `integration.pharmacie.identifiant-source-invalide` (un rejeu du même contenu ne pourrait réussir). | `AnalyseurPharmacieTest`, `RecevoirAdministrationRasTest` |
| R3 | Un message `segment-obligatoire-absent` (ou à identifiant source invalide) n'est **pas rejouable** depuis l'écran (`estRejouable=false`, contenu non conservé) : seule la source peut le corriger ; l'écran affiche « À faire renvoyer par la source ». | `RecevoirAdministrationRasTest`, `ReceptionPharmacieControllerTest` |
| R4 | Si le journal de configuration refuse l'entrée d'un rejeu (règle métier ou valeur rejetée par ses objets valeur), le rejeu est annulé et le refus porte le motif exact `integration.message.rejeu-non-journalise` (422), cause chaînée ; la trace et le contenu restent inchangés. Une panne du journal (base indisponible) n'est pas traduite : elle remonte (500 / AR) et n'est journalisée qu'une fois, par le traitement global des erreurs. | `RecevoirAdministrationRasTest`, `ReceptionPharmacieControllerTest` |
| R5 | Deux refus concurrents du même MSH-10 ne publient qu'une notification `MessageEnException` : seule l'entrée d'une trace en exception l'annonce. | `RecevoirAdministrationRasTest` |
| R6 | `VERROU` nomme ses colonnes ; HKDF-SHA-256 dans un seul utilitaire (`commun.infrastructure.chiffrement.DerivationCles`) partagé par les deux chiffrements, clés dérivées inchangées ; le chiffrement de la quarantaine quitte le paquet `adaptateur` (il n'implémente aucun port) ; la doublure `IntegrationMemoire` annule la trace `RECU` sur refus, comme PostgreSQL. | `ChiffrementIdentifiantsAdaptateurTest` et `ChiffrementQuarantaineTest` (empreinte et textes chiffrés de référence produits par le code d'avant, commit b8ef1da), `DerivationClesTest` (sortie figée), `IntegrationMemoireTest` |

## 2. Choix de R3 (cohérence avec `09_integrations_hl7.md` §2)

Le §2 demande qu'un message dont un segment obligatoire manque reste « lisible, motif nommé, rejouable après correction ». La
correction d'un tel message ne peut venir que de la source : rejouer le contenu conservé, inchangé, échouerait toujours. Le
message reste donc **rejouable par la source** — un renvoi du même MSH-10 retraite une trace en exception (ENF-14) — mais il n'est
**pas proposé au rejeu depuis l'écran** : `estRejouable=false`, et le contenu n'est pas conservé (minimisation, Loi 25 : rien n'est
gardé qui ne servira pas). L'écran affiche le libellé existant « À faire renvoyer par la source ». Les refus corrigeables par
configuration (correspondance, usager, catalogue) restent rejouables depuis l'écran. Les deux familles se distinguent par le type
du refus (`RefusDuContenu`, refus que seule la source peut corriger).

Classement explicite des motifs :

| Motif | Rejouable depuis l'écran | Raison |
|---|---|---|
| `integration.message.segment-obligatoire-absent`, `integration.pharmacie.identifiant-source-invalide` | non | contenu à corriger par la source (`RefusDuContenu`) |
| `integration.evenement-non-pris-en-charge` | non | aucun paramétrage ne fait traiter cet événement ; un rejeu du même contenu échouerait toujours (`RefusDuContenu`) |
| `pharmacie.administration.quantite-invalide` | oui (dette) | même nature que les précédents (RXA-6 à corriger par la source), mais le refus vient de la pharmacie par son port publié, en `ValidationEchouee` générique que l'intégration ne peut distinguer d'une validation corrigeable par configuration ; le reclasser exige un refus typé publié par la pharmacie (story à ouvrir) |
| correspondances, usager, catalogue, séjour | oui | corrigeables par la configuration du tenant ou par l'admission de l'usager |

## 3. Séquence (réception, avec les précisions)

```mermaid
sequenceDiagram
  participant S as Source
  participant RM as RecevoirMessageGestionnaire
  participant DB as PostgreSQL
  S->>RM: message MSH-10 = X
  Note over RM,DB: unité de travail 1
  RM->>DB: SET LOCAL lock_timeout ; INSERT trace RECU ON CONFLICT DO NOTHING ; SELECT … FOR UPDATE
  alt attente > lock_timeout
    RM-->>S: 503 / ACK AR « reception-occupee » (aucune trace ; la source rejoue)
  else trace définitive
    RM-->>S: ACK AA doublon
  else
    RM->>RM: traitement ; issue TRAITE / SANS_EFFET
    alt refus métier
      Note over RM,DB: unité 1 annulée (la trace RECU disparaît) ; unité de travail 2
      RM->>DB: réserver de nouveau
      alt trace devenue définitive entre-temps (C1)
        RM-->>S: ACK AA doublon, aucune quarantaine
      else
        RM->>DB: EXCEPTION ; contenu chiffré si corrigeable par configuration ; notification si la trace n'était pas déjà en exception (R5)
        RM-->>S: ACK AE
      end
    end
  end
```

## 4. Contrat

Aucune route nouvelle. Codes ajoutés : `integration.message.reception-occupee` (503, `Retry-After`),
`integration.pharmacie.identifiant-source-invalide` (motif de quarantaine), `integration.message.rejeu-non-journalise` (422).
Propriété : `vinamedic.integration.reception.attente-verrou-maximale` (durée, 100 ms à 30 s, défaut 2 s). Pool :
`spring.datasource.hikari.maximum-pool-size` (`VINAMEDIC_DB_POOL_MAXIMUM`, défaut 20).

## 5. Grille OWASP (delta)

| Risque | Contrôle | Essai |
|---|---|---|
| API4 — consommation de ressources | attente de verrou bornée, pool explicite : un afflux de doublons ne bloque pas le pool | `ReservationConcurrenteTest` |
| API6 — flux métier sensibles | une trace devenue définitive n'est jamais remplacée ; un rejeu non journalisé est annulé | `ReservationConcurrenteTest`, `RecevoirAdministrationRasTest` |
| API8 — mauvaise configuration | refus nommés (503, 422) au lieu d'erreurs 500 | idem |
| Confidentialité (ASVS V6, V8) | un contenu non rejouable n'est pas conservé ; dérivation des clés inchangée et unique | `ChiffrementIdentifiantsAdaptateurTest` |
