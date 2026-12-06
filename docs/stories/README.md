# Carnet des stories — VinaMedic

Découpage des lots L1 à L5 de la [feuille de route](../SQCN-SRI-2026-5126-01_Dossier_Analyse/04_roadmap/01_roadmap.md) en
stories livrables une à une. Chaque story sert des exigences `EF-xx` du
[dossier d'analyse](../SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/01_exigences_fonctionnelles.md) ; leur critère
d'acceptation y fait foi. Une story ne démarre que lorsque ses dépendances sont fusionnées dans `develop`.

## Processus d'une story

1. Branche `feature/VM-xx-<sujet>` depuis `develop`.
2. Conception avant le code : séquence, modèle (MCD), contrat d'API, grille OWASP — dans `docs/stories/VM-xx.md`.
3. Code dans les paquets imposés (CLAUDE.md § Architecture), référentiels en tables du tenant (jamais d'enum figé pour une donnée
   métier), Liquibase par **nouveau** changeset, Spring Data JPA pour les nouveaux adaptateurs.
4. Portes vertes : `mvn verify` (ArchUnit, JaCoCo ≥ 96 % par classe, **scénarios BDD de la story** dans `backend/src/bdd/scenarios/`,
   un par critère d'acceptation, joués sur l'API réelle), `npm run verifier`, spec e2e écrite et compilée, OpenAPI régénéré, ligne SLO,
   matrice d'accès du pentest, matrice de traçabilité.
5. Revue par le sous-agent `gardien-architecture`, puis commit, poussée de la branche et fusion dans `develop`.

E2E Playwright : joués **à la fin d'une vague**, sur `develop` fusionné (specs de la vague + `ecrans.spec.ts`, 4 largeurs), jamais à
chaque story. Suite e2e complète, mutation et JMeter : en fin de semaine ou la nuit (signalés au bilan).

## Vagues

Les stories d'une même vague n'ont pas de dépendance entre elles et touchent des modules distincts : elles peuvent avancer en
parallèle.

| Story | Titre | Exigences | Module(s) | Dépend de | Vague | État |
|---|---|---|---|---|---|---|
| VM-01 | Référentiel des antimicrobiens : molécules, classe ATC, voies, DDD de référence datée, sélection « sous surveillance » | EF-02, EF-19, EF-24 | `pharmacie` (nouveau) | — | A | Fusionnée dans develop — [fiche](VM-01.md), [ADR 0041](../adr/0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md) |
| VM-02 | Authentification locale et politique de mot de passe ; réinitialisation en libre-service | EF-30 (local), EF-32 | `identite` | — | A | Fusionnée dans develop — [conception](VM-02.md), [ADR 0039](../adr/0039-session-locale-signee-par-la-plateforme.md) ; suite avant production : VM-02b |
| VM-02b | Durcissement avant production de la connexion locale : limiteur de débit à mémoire bornée (cache LRU/TTL), quotas compatibles avec le NAT des établissements, durée absolue de session, permis Argon2 pris hors transaction ; garde-fou contre le contexte `demo` hors profil local | EF-30, EF-32, DV-4.17 | `identite`, `infra` | VM-02 | B | Fusionnée dans develop — [conception](VM-02b.md), [ADR 0044](../adr/0044-connexion-locale-nat-duree-absolue-garde-demarrage.md) |
| VM-03 | Édition concurrente : lecture libre, seconde écriture refusée (409 nommant l'auteur de la version courante) | EF-03 | `commun`, un agrégat pilote | — | A | Fusionnée dans develop — [conception](VM-03.md), [ADR 0040](../adr/0040-edition-concurrente-verrou-optimiste.md) |
| VM-04 | Administrations d'antibiotiques reçues de GespharX (HL7 RAS/RDE) au jour près | EF-21, EF-22, EF-25 | `pharmacie`, `integration` | VM-01 | B | Fusionnée dans develop — [conception](VM-04.md), [ADR 0042](../adr/0042-administrations-hl7-correspondances-et-quarantaine-rejouable.md) |
| VM-04b | Robustesse de la réception HL7 : essai de la trace devenue définitive entre deux transactions, `reserver` en propagation MANDATORY, `lock_timeout` et pool dimensionné, RXA-2 numérique et clé bornée, rejeu non proposé pour un message incomplet | EF-21 | `integration`, `pharmacie` | VM-04 | C | Fusionnée dans develop — [conception](VM-04b.md) |
| VM-05 | Antibiogrammes reçus de Softmic : sensibilités S/I/R par antibiotique, rattachées au résultat | EF-22, (EF-18) | `microbiologie` (nouveau), `laboratoire` | VM-01 | B | Fusionnée dans develop — [conception](VM-05.md), [ADR 0043](../adr/0043-antibiogrammes-module-microbiologie-versions-en-ajout-seul.md) |
| VM-06 | Annuaire LDAPS (Active Directory), révocation par groupe ; MFA TOTP hors réseau | EF-30 (LDAPS), EF-31, EF-33 | `identite` | VM-02 | B | Fusionnée dans develop — [conception](VM-06.md) ; suite avant production : VM-06b |
| VM-06b | Avant production de l'annuaire : débit et délai progressif sur la ré-authentification de l'enrôlement ; mandataires de confiance refusés par défaut (démarrage refusé hors local/test sans `VINAMEDIC_MANDATAIRES_INTERNES`) ; essai sur vrai Tomcat de la confiance `X-Forwarded-For` ; réseaux d'annuaire hors VPC et hors boucle locale ; écart de temps compte inconnu/inscrit mesuré ou nommé | EF-30, EF-33, DV-4.17 | `identite`, `infra` | VM-06 | C | Fusionnée dans develop — [fiche](VM-06b.md), [ADR 0058](../adr/0058-durcissement-annuaire-avant-production.md) |
| VM-07 | Consommation : DDD, DOT, LOT pour 1 000 jours-présence ; antibiotiques avant et pendant l'infection | EF-08, EF-26 | `consommation` (nouveau) | VM-04 | C | Fusionnée dans develop — [conception](VM-07.md), [ADR 0047](../adr/0047-consommation-calculee-a-la-lecture.md) |
| VM-08 | Ligne du temps de l'usager : antibiotiques, cultures, FSC, CRP, créatinine, dosages | EF-12 | `suivi` (nouveau), `laboratoire` (mesures suivies), `parcours`, frontend | VM-04, VM-05 | C | Fusionnée dans develop — [conception](VM-08.md), [ADR 0049](../adr/0049-ligne-du-temps-composee-a-la-lecture.md) |
| VM-09 | Listes de travail par unité, clinique, spécialité ; annotation ; transfert du suivi | EF-09, EF-17 | `suivi` | VM-08 | D | Fusionnée dans develop (e2e en fin de vague) — [fiche](VM-09.md), [ADR 0053](../adr/0053-listes-de-travail-composees-a-la-lecture.md) |
| VM-10 | Règles de dépistage versionnées et paramétrables ; alertes priorisées (nouvelles, doublons, report) ; avertissements de prescription | EF-10, EF-11, EF-23, EF-29 | `decision` (nouveau) | VM-04, VM-05 | C | Fusionnée dans develop — [conception](VM-10.md), [ADR 0048](../adr/0048-depistage-apres-validation-passage-quotidien-cle-usager-regle.md) |
| VM-11 | Antibioprophylaxie chirurgicale : choix, moment, durée jugés par règles | EF-28 | `decision` | VM-10 | D | Fusionnée dans develop (e2e en fin de vague) — [conception](VM-11.md), [ADR 0051](../adr/0051-antibioprophylaxie-cas-chirurgical-saisi-conformite-a-la-lecture.md) |
| VM-12 | Interventions typées et leur suivi ; historique immuable | EF-13 | `intervention` (nouveau) | VM-10 | D | Fusionnée dans develop (e2e en fin de vague) — [conception](VM-12.md), [ADR 0052](../adr/0052-interventions-historique-en-ajout-seul-alerte-traitee-par-port-publie.md) |
| VM-13 | Notes évolutives par modèles, PDF/A, codes à barres, contenu minimal ; signature électronique | EF-14, EF-15, EF-16 | `intervention` | VM-12 | E | Fusionnée dans develop (e2e en fin de vague) — [conception](VM-13.md), [ADR 0054](../adr/0054-notes-evolutives-scellees-pdfa.md) ; suite : VM-13b |
| VM-14 | Antibiogrammes cumulés (premier isolat, seuil minimal), export | EF-18 | `microbiologie` | VM-05 | C | Fusionnée dans develop — [fiche](VM-14.md), [ADR 0046](../adr/0046-antibiogramme-cumule-calcule-a-la-lecture.md) ; suite : VM-14b |
| VM-14b | Suites de l'antibiogramme cumulé : plan d'exécution prouvé sur le jeu `volume` (boucle imbriquée), branche « filtre d'unité » mesurée, contrats `PresencesUnites` et `RepertoireInstallations`, export portant périmètre et version des paramètres, OpenAPI des réponses, export commun factorisé (`commun.infrastructure.export`), filtre de recherche dans les listes de cases (installations, unités) | EF-18, EF-04, EF-06 | `microbiologie`, `parcours`, `commun` | VM-14 | D | Fusionnée dans develop — [fiche](VM-14b.md) |
| VM-15 | Rapports préconfigurés et ad hoc, filtres combinés, graphiques, exports PDF / Excel / CSV | EF-04 à EF-07 | `rapport` (nouveau) | VM-07, VM-12 | E | Fusionnée dans develop (e2e en fin de série) — [conception](VM-15.md), [ADR 0055](../adr/0055-rapports-composes-par-sources-publiees.md) ; suite : VM-15b |
| VM-15b | Suites des rapports : valeurs proposées aux filtres (listes des dimensions au lieu de codes saisis), choix de la mesure tracée par le graphique, période d'export d'un rapport préconfiguré résolue par le serveur plutôt que par le client | EF-04, EF-06, EF-07 | `rapport` | VM-15 | D | Fusionnée dans develop — [fiche](VM-15b.md) |
| VM-16 | Corrélations résistance ↔ consommation ↔ *C. difficile* par niveau | EF-27 | `rapport` | VM-07, VM-14 | F | Fusionnée dans develop (e2e en fin de série) — [conception](VM-16.md), [ADR 0056](../adr/0056-correlations-par-niveau-et-periode.md) ; suite : VM-16b |
| VM-16b | Suites des corrélations : événements issus de résultats de toxine sans culture (module `laboratoire`, analyses désignées par le tenant), corrélation à décalage temporel (consommation de la tranche précédente) | EF-27 | `rapport`, `laboratoire` | VM-16 | D | Fusionnée dans develop — [fiche](VM-16b.md), [ADR 0059](../adr/0059-evenements-sans-culture-et-correlation-decalee.md) |
| VM-01-R | Reprise du référentiel des antimicrobiens : annulation journalisée et motivée d'une DDD ou d'un retrait de surveillance saisis par erreur **qui n'ont pas encore pris effet** ; correction motivée d'une saisie passée ([ADR 0041](../adr/0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md), conséquences) | EF-19, EF-24, EF-34 | `pharmacie` | VM-01 | B | Fusionnée dans develop — [fiche](VM-01-R.md), [ADR 0057](../adr/0057-reprise-du-referentiel-journalisee-dans-la-transaction.md) |
| VM-13b | Suite des notes évolutives : liste des types de document proposée à la saisie d'un modèle ; compte local du jeu volume pour tirer la signature (plan `vm13`) | EF-14, EF-15 | `intervention`, `identite` | VM-13 | D | Fusionnée dans develop — [fiche](VM-13b.md) |
| VM-13c | Dépôt des notes signées au dossier de l'usager, par stratégie du tenant (aucun, HL7 MDM^T02/T10 par MLLP, récupération par l'API avec accusé), boîte d'envoi rejouable, divulgation consignée | EF-14, EF-16 | `intervention`, `audit` | VM-13b | E | Fusionnée dans develop — [fiche](VM-13c.md), [ADR 0060](../adr/0060-depot-des-notes-par-strategie-du-tenant.md) |
| VM-13d | Signature des notes par le certificat de l'établissement (cachet ICP, PAdES), au choix du tenant | EF-15 | `intervention` | VM-13c | E | Fusionnée dans develop — [fiche](VM-13d.md), [ADR 0061](../adr/0061-signature-par-certificat-de-l-etablissement.md) |
| VM-13e | Signature des notes par le cachet VinaSign de l'organisation (empreinte seule, horodatée RFC 3161, vérifiée hors ligne ; PDF PAdES), troisième stratégie du tenant | EF-15 | `intervention` | VM-13d | E | Fusionnée dans develop — [fiche](VM-13e.md), [ADR 0062](../adr/0062-signature-des-notes-par-vinasign.md) |
| VM-17 | Ajustement rénal à revoir : créatinine récente au seuil pendant une molécule visée (stratégie de dépistage, analyse désignée par le tenant) | EF-10 | `decision`, `laboratoire` | VM-10, VM-08 | F | Fusionnée dans develop — [fiche](VM-17.md) |
| VM-18 | Médecin prescripteur reçu de la pharmacie (ORC-12) : filtre et tri par médecin dans la consommation et les rapports | EF-04, EF-07 | `pharmacie`, `consommation`, `rapport` | VM-04, VM-15 | F | Fusionnée dans develop — [fiche](VM-18.md) |
| VM-19 | Motif d'admission reçu de l'ADT (PV2-3) : filtre et tri des séjours et des listes de travail par motif | EF-17 | `parcours`, `suivi` | VM-09 | F | Fusionnée dans develop — [fiche](VM-19.md) |
| VM-20 | Jeux de messages d'eClinibase, Med-Urge et Stat-Urgence : connecteurs paramétrés, acceptation prouvée par système | EF-22 | `integration`, `parcours` | VM-04 | F | Fusionnée dans develop — [fiche](VM-20.md) |
| VM-21 | Journal des accès chaîné (empreintes) et écran de consultation | EF-34 | `identite`, `audit` | VM-06 | F | Fusionnée dans develop — [fiche](VM-21.md) |
| VM-22 | Couverture des traductions : catalogue fr-CA complet et parité fr-CA / en-CA vérifiés côté client | EF-01 | frontend | — | F | Fusionnée dans develop — [fiche](VM-22.md) |
| VM-23 | Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 : indicateurs et règles exigés, prouvés | EF-19 | `decision`, `consommation`, `rapport` | VM-07, VM-10 | F | À faire |
| VM-24 | Processus P1 à P6 de bout en bout (scénario BDD et e2e) | EF-20 | tous | VM-17 à VM-23 | F | À faire |
| VM-25 | Maquettes de la solution (fiches .md et vues .svg par écran, rattachées aux EF) et écrans alignés | EF-01 à EF-34 | docs, frontend | — | F | Maquettes fusionnées dans develop ; alignement des écrans : voir écarts — [fiche](VM-25.md), [maquettes](../maquettes/README.md) |
| VM-26 | Filtres combinés des listes cliniques (alertes, interventions, listes de travail) : valeurs multiples, unité, règle, médecin, période, portés par l'URL — écarts [E-04 à E-06](../maquettes/README.md) | EF-04, EF-17 | `decision`, `intervention`, `suivi`, client | VM-18, VM-19 | F | À faire |
| VM-27 | Usager et lieu dans les alertes et les interventions ; alertes ouvertes sur la fiche de l'usager — écarts E-09 à E-11 | EF-11, EF-13, EF-17 | `decision`, `intervention`, `patient`, client | — | F | À faire |
| VM-28 | Portée par unité des alertes pour le pharmacien d'unité (matrice des opérations) — écart E-12, à confirmer par un essai | EF-11 | `decision`, `identite` | — | F | À faire |
| VM-29 | Retrait des restes de PCI visibles (codes, aides, écran « Formulaires d'événement ») — écart E-03 | EF-01 | client, `configuration` | VM-22 | F | À faire |
| VM-30 | Exports manquants : antibiogramme cumulé en PDF, consommation et séjours en Excel/PDF — écart E-14 | EF-06 | `microbiologie`, `consommation`, `parcours` | — | F | À faire |
| VM-31 | Tableau de bord d'antibiogouvernance (alertes, interventions, acceptation, consommation) — écart E-15 | EF-11, EF-20 | `rapport`, client | VM-23 | F | À faire |
| VM-32 | Paramètres des règles de dépistage en listes de valeurs plutôt qu'en codes saisis — écart E-16 | EF-23 | `decision`, client | — | F | À faire |
| VM-33 | Choix des médecins par cases sur l'écran de consommation (comme les rapports) — écart E-21, suite de VM-18 | EF-04 | `consommation`, client | VM-18 | F | À faire |
| VM-34 | Journal des accès : empreinte à clé (HMAC, clé hors base) ou ancrage externe de la tête ; vérification incrémentale et asynchrone — limites de l'ADR 0064 | EF-34 | `identite` | VM-21 | M | À faire |
| VM-BDD | Scénarios BDD d'acceptation (API réelle, `backend/src/bdd`) des stories fusionnées sans eux : VM-01, 02, 02b, 03, 04, 04b, 05, 06, 07, 08, 10, 14 ; README de `src/bdd` à recaler sur l'AO VinaMedic | EF de ces stories | `backend/src/bdd` | — | D | Fusionnée dans develop — fonctionnalités 13 à 21 de [`src/bdd`](../../backend/src/bdd/README.md) (requêtes décrites en JSON, `EtapesRequetes`) |

EF-01 (français), EF-20 (programme complet) et EF-34 (journal immuable, déjà servi par `audit`) se vérifient à chaque story.
