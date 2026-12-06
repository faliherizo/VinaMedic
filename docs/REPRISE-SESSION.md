# Reprise de session — VinaMedic

Point d'entrée d'une session Claude Code ouverte dans VS Code sur `~/project/VinaMedic`. La mémoire du projet
(`~/.claude/projects/-Users-faliherizo-project-VinaMedic/memory/`) se charge seule ; ce document dit où l'on en est.

## Le produit

VinaMedic répond à l'AO **SQCN-SRI-2026-5126-01** (Santé Québec, CISSS de la Côte-Nord) : logiciel d'antibiogouvernance.
Dépôt SEAO le **17 décembre 2026, 13 h 30** ; questions à l'organisme au plus tard le **10 décembre 2026**.
Tout part du [dossier d'analyse](SQCN-SRI-2026-5126-01_Dossier_Analyse/README.md) ; lire d'abord
[la validation de l'appel d'offres](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md) — deux
critères bloquants (DV-1.2, DV-4.1) décident de la soumission.

## Série VM-17 à VM-24 close (6 décembre 2026) — écarts EF-01, EF-04/07, EF-10, EF-17, EF-19, EF-20, EF-22, EF-34

- Fusionnées dans develop : VM-17 (EF-10), VM-18 (EF-04/07), VM-19 (EF-17), VM-20 (EF-22), VM-21 (EF-34, journal des accès
  chaîné, ADR 0064), VM-22 (EF-01), VM-23 (EF-19, [matrice de conformité](analyse-metier/02-conformite-circulaire-2011-021-apes-2021.md)),
  VM-24 (EF-20, BDD 24 : P6 → P5 sur un même usager), VM-25 (maquettes).
- Fin de série : `mvn verify -Dopenapi.regenerer=true` vert (6 564 essais, toutes portes JaCoCo), `npm run verifier` vert
  (1 716 essais, portes par fichier), BDD 305/305.
- **Reste de la fin de série** : e2e des specs vm18, vm19, vm20, vm21, vm24 et `ecrans.spec.ts` aux 4 largeurs, contre la pile
  reconstruite (`docker compose up -d --build`, puis `docker compose --profile e2e run --rm e2e tests/vm18-… …`) — **non
  exécutés** : charge du poste à 100 dans la nuit du 6 décembre.
- Nouveau carnet : VM-34 (journal des accès : empreinte à clé, vérification incrémentale), VM-35 à VM-37 (écarts EF-19).
- Signalé, non traité :
  - `PlanVolumeAntibiogrammeCumuleTest` dépasse son budget de 2 s sous forte charge (2 des 4 vérifications complètes de la
    nuit) et passe seul ; budget non relâché ;
  - la classe `champ champ-case` n'a aucun style : cases à cocher sous 44 px dans `FiltresDesAlertes`,
    `FiltresDesInterventions`, `ChampsContenuRegle` (corrigé dans le journal des accès par la classe `.case`) ;
  - index GitNexus périmé, réindexation en échec (base tenue par un autre processus).

## VM-13e — signature des notes par VinaSign (3 décembre 2026)

Troisième stratégie `VINASIGN` ([fiche](stories/VM-13e.md), [ADR 0062](adr/0062-signature-des-notes-par-vinasign.md)) : VinaMedic
fait cacheter l'**empreinte** de la note par l'organisation du tenant chez VinaSign (`~/project/VinaSign`, mode empreinte), par le
**contrat HTTP v1**, pas par le SDK Java (non publié ; Jackson 2, PDFBox 2, Boot 3.5). Coffre : `VINAMEDIC_NOTES_VINASIGN_SERVEUR`,
`…_APPLICATIONS` (JSON {tenant: {clientId, kid, clePrivee PKCS#8}}), `…_ANCRES` (PEM des cachets). Vérification hors ligne par les
ancres ; PDF PAdES horodaté ; VinaSign en panne : 503. Les scelleurs et les signataires CMS du PDF sont des registres (une stratégie
de plus = un bean). **À signaler à VinaSign** : le contrat OpenAPI v1 décrit mal `POST /api/v1/empreintes/signature` (collision des
schémas `Demande`/`Signature`) ; le CMS d'empreinte porte `signing-time` (PAdES strict). **Non éprouvé** : tir contre un VinaSign réel.
Vérification de fin de série : `mvn verify` (6 394 essais, lignes 99,91 %, branches 97,49 %, portes par classe), `npm run verifier`
(1 655 essais), e2e `vm13e`, `vm13d` et `ecrans.spec.ts` aux 4 largeurs (480/480). **Correctif de fin de série** (dette VM-10) : la
réservation de la boîte du dépistage dépassait la taille du lot (sous-requête `FOR UPDATE SKIP LOCKED` réévaluée par le plan ; 12
réservés pour 10) et pouvait laisser un usager au passage suivant sous concurrence ; lot en CTE `MATERIALIZED`, cas ajouté au contrat
`BoiteDepistageContrat` (doublure et PostgreSQL). **Non joués** : suite e2e complète, PIT/Stryker, tirs JMeter.

## Série VM-13c / VM-13d close (2 décembre 2026) — bâtie sans les réponses du client

Analyse métier [dépôt et signature des notes](analyse-metier/01-depot-et-signature-des-notes.md) (R-1 à R-10), décisions
[ADR 0060](adr/0060-depot-des-notes-par-strategie-du-tenant.md) et [ADR 0061](adr/0061-signature-par-certificat-de-l-etablissement.md).
Fusionnées dans develop : **VM-13c** (dépôt au dossier de l'usager par stratégie du tenant : aucun, HL7 MDM par MLLP, récupération
par l'API ; Q-06 servie quelle que soit la réponse) et **VM-13d** (signature par la plateforme ou par le certificat de
l'établissement, PDF PAdES ; Q-08 servie). Certificats au coffre : `VINAMEDIC_NOTES_CERTIFICATS` (JSON par tenant, jamais
versionné). Vérification de fin de série : `mvn verify` (6 349 essais ; 5 classes VM-13d sous la porte par classe, corrigées),
`npm run verifier` (1 651 essais), e2e de la série et `ecrans.spec.ts` aux 4 largeurs. Écarts nommés : DSQ non retenu, révocation
non consultée, pas d'horodatage d'autorité (PAdES B-B). **Non joués** : suite e2e complète, PIT/Stryker, tirs JMeter.

## Série de stories de dette close (2 décembre 2026)

Fusionnées dans develop : VM-BDD, VM-01-R (ADR 0057), VM-06b (ADR 0058), VM-14b, VM-15b, VM-16b (ADR 0059), VM-13b. Vérification
de fin de série passée : `mvn verify` (6 179 essais, portes JaCoCo par classe et agrégée), `npm run verifier` (1 622 essais,
100 % lignes ; construit désormais le livrable), e2e de la série et `ecrans.spec.ts` aux 4 largeurs (572 essais) dans la pile
conteneurisée. VM-13c, alors bloquée (Q-06, Q-08), a été bâtie ensuite sans les réponses (voir ci-dessus). **Non joués** :
suite e2e complète, PIT/Stryker, tirs JMeter (cadence : fin de semaine ou nuit). Rejouer les e2e de signature plus de deux fois en
15 min épuise la borne des ressaisies (10 par personne) : redémarrer l'API de la pile entre deux rejeux.

## Ce qui est fait (27 novembre 2026)

| Bloc | État |
|---|---|
| PDF de l'AO → Markdown | `00_sources/` (4 documents, 85 critères), `scripts/convertir_pdf_ao.py` |
| Analyse, exigences | EF-01..34, ENF-01..28, soumissionnaire, EC-01..16, matrice de traçabilité générée, opérations par rôle |
| Architecture | Solution, C1–C4, MCD, séquences, BPMN 2.0 (P1–P6, `.bpmn` validés), déploiement, CI/CD-DevSecOps, référentiels dynamiques, HL7, sécurité |
| Squelette | Repris de la plateforme PCI (`~/project/vina-si-pinf`, **à ne jamais modifier**) : console superadmin (`locataire`), identité, référentiel, organisation, configuration, audit, rétention, portabilité, notification, incident, intégration (HL7/MLLP), patient, parcours, laboratoire |
| Persistance | Spring Data JPA (agrégats) + `JdbcClient` (lectures d'indicateurs), Liquibase par module, PostgreSQL 17 + RLS |
| Interface | React 19 + Vite + TanStack Query + i18next ; site vitrine = route publique `/vitrine` du même client (`PageVitrine`), liée depuis `/connexion` |
| Essais | JUnit/ArchUnit/BDD (`backend/src/bdd`), Vitest, Playwright (`e2e/`), JMeter (`perf/`), intrusion (`pentest/`) |
| CI/CD | `.github/workflows` : `ci` (verify, interface, écrans, infra), `devsecops` (secrets, SAST, dépendances, IaC, images+SBOM, intrusion), `intrusion`, `perf`, `tls` |
| Infrastructure | `infra/terraform` (AWS ca-central-1 : VPC 3 étages, RDS PG17 Multi-AZ, ECS Fargate, ALB+WAF, NLB MLLP/TLS, Backup verrouillé) + `terraform test` |

## Ce qui reste — dans l'ordre

1. **Décision de soumettre** : envoyer Q-01 à Q-08 ([questions](SQCN-SRI-2026-5126-01_Dossier_Analyse/06_questions_client/01_questions_ouvertes.md)) avant le 10 décembre.
   **Q-09 à porter au client (proposée par VM-07, non encore inscrite au dossier d'analyse)** : définition attendue de
   l'« épisode infectieux » d'EF-26 (date du prélèvement positif ? jugement clinique ?) et durées par défaut des fenêtres « avant »
   et « pendant » ; VinaMedic laisse aujourd'hui l'utilisateur choisir la date et les durées ([VM-07 §1](stories/VM-07.md)).
   **Q-10 à porter au client (proposée par VM-11, non encore inscrite au dossier d'analyse)** : un système de bloc opératoire
   (ou l'ADT, segment PR1) transmet-il le type d'intervention et les heures d'incision et de fin ? Par quel message (SIU^S12,
   ADT^A08) ? Sans lui, le cas chirurgical de l'antibioprophylaxie est saisi par le pharmacien ([VM-11 §1](stories/VM-11.md),
   [ADR 0051](adr/0051-antibioprophylaxie-cas-chirurgical-saisi-conformite-a-la-lecture.md)).
2. **Modules métier** à bâtir sur le squelette (`domaine` / `application` / `infrastructure`, ArchUnit les surveille) :
   `pharmacie`, `microbiologie`, `consommation` (DDD/DOT/LOT), `decision` (règles de dépistage), `suivi` (listes de travail,
   ligne du temps), `intervention` (notes, signature), `rapport`. Ordre et lots : [feuille de route](SQCN-SRI-2026-5126-01_Dossier_Analyse/04_roadmap/01_roadmap.md).
3. **Référentiels dynamiques** : antibiotiques, pathogènes, unités, règles, listes déroulantes = tables gérées à l'écran, jamais
   d'enum figé ni de liste en dur ([08_referentiels_dynamiques.md](SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md)).
4. Vitrine : jouer son audit e2e (`ecrans.json`, 4 largeurs) contre la pile ; décider si elle devient la page d'accueil `/` des visiteurs sans session.
5. Premier tir `pentest/` et `perf/` contre la pile locale ; la matrice `pentest/donnees/matrice-acces.json` s'enrichit à
   chaque route nouvelle.

## Pile locale

`docker compose up -d --build --wait` publie des ports **distincts de la plateforme PCI**, qui tourne souvent en même temps sur ce
poste : PostgreSQL 55436, API 8103, client web 5186 (vitrine : <http://localhost:5186/vitrine>), MLLP 127.0.0.1:25753,
Keycloak 8105, bac à sable Entra 8106. Hors conteneur : API e2e 8092, client Vite 5181. Le `verify` ne charge pas les données
de démonstration (contexte Liquibase `demo`) : les éprouver en démarrant l'API en profil `local`.

## Interventions (VM-12, 28 novembre 2026)

Module `intervention` livré sur `feature/VM-12-interventions` (non fusionné) : [fiche](stories/VM-12.md), [ADR 0052](adr/0052-interventions-historique-en-ajout-seul-alerte-traitee-par-port-publie.md). Reste : notes et signature (VM-13) ; tir JMeter `vm12` (lecture et écriture, fin de semaine) et e2e `vm12-interventions.spec.ts` (fin de vague) à jouer.

## Dettes héritées du socle PCI (à solder avant ou avec les modules métier)

| Dette | Où | Pourquoi elle reste |
|---|---|---|
| `IndicateurTableau` garde `CAS_SUIVIS`, `ALERTES_*`, `ECLOSIONS_OUVERTES`, `SIGNAUX` (permissions de modules retirés) | `backend/…/configuration/domaine/valeur/IndicateurTableau.java` et ses essais | Les remplacer par les indicateurs VinaMedic (DDD/DOT, interventions) quand `consommation` existera ; le front ne sait déjà plus les afficher |
| `TypeNotification` : `ALERTE_PORTEUR` (→ `/alertes`), `COMPLICATION` (→ `/analytique/evenements`) ; sujets de courriel « alerte de porteur » | `notification`, `messages*.properties` | Routes retirées : à remplacer par les alertes d'antibiogouvernance (module `decision`) |
| Permissions `analytique.exporter-nominatif`, `analytique.ventiler-medecin` encore déclarées | `backend` (règles d'accès) | L'essai pentest 09 attend qu'aucune permission ne reste sans route |
| `FamilleConservation.SURVEILLANCE` | `retention` | À renommer (ADR 0031) |
| Consigne d'aide de démonstration rattachée à la clé `cas` | `db/changelog/configuration/schema.sql` | Apparaît « orpheline » ; nouveau changeset requis (jamais modifier un changeset appliqué) |
| Paramètres liés par `record` (`@ParameterObject`) : un 400 sans `erreurs[].champ` | `commun/api/controller/TraitementErreursController` | Gérer `BindException` comme `MethodArgumentTypeMismatchException` pour nommer le champ |
| Preuve e2e EF-017 (portée par installation) supprimée avec les cas de surveillance | `e2e/` | Couverte côté Java (`ReadmissionsControllerTest`) ; à rejouer en e2e sur les listes de travail |
| `.claude/settings.json` hérité : permissions d'autres projets | `.claude/` | Non modifié volontairement ; à épurer par l'utilisateur |
| Chiffres gitnexus de `CLAUDE.md`/`AGENTS.md` (index d'origine) | racine | Relancer `gitnexus analyze .` dans VinaMedic |
| VM-08 : pas de jeu `volume` de mesures suivies ni de cultures classées (`est_culture`) ; le plan `vm08` ne mesure que les administrations | `perf/`, `laboratoire/volume` | Reste à faire avant le tir `vm08` (ENF-24) : générer des résultats classés culture et des mesures suivies pour les usagers du jeu |
| VM-08 : la désignation des analyses suivies et des analyses de culture est lue une fois par groupe OBR (deux lectures), et chaque OBX numérique est résolue par une requête de correspondance | `TraductionResultatGestionnaire` | Mise en cache par message (ou résolution par lot au port `ValeursCatalogue`) à faire si le tir ST-01 bis le montre |
| VM-08 : résultats reçus avant la désignation des analyses de culture ou suivies non reclassés ; résultats qualitatifs non retenus | `laboratoire` | Aucun contenu de message conservé (ENF-021) ; reprise par renvoi des messages par le SIL si l'établissement l'exige |
| VM-08 : démonstration sans séjour ni antibiogramme pour l'usager de la ligne du temps | `db/changelog/*/demo-vm08-*` | Ajouter un séjour (connecteur et unité de démonstration) et un antibiogramme rattaché à l'hémoculture |
| `limit_req_zone $binary_remote_addr` compte l'adresse du nœud ALB (aucun `real_ip_header` / `set_real_ip_from`) : tout le trafic partage un compteur | `frontend/docker/nginx/vinamedic.conf.template:10` | Relevé par la contre-revue de VM-02 ; ticket séparé (configurer `real_ip_header X-Forwarded-For` limité au réseau du répartiteur) |
| `ConcurrenceDecisionTest#doitPartagerLaBoiteEntreDeuxReservationsSimultaneesSansDoublon` intermittent (18 usagers réservés sur 20, `SKIP LOCKED`) | `decision` (VM-10), relevé par VM-11 | Course possible entre deux réservations de la boîte d'envoi : à examiner (réservation vs. essai), jamais masquer par `rerunFailingTestsCount` |

## Portes à passer avant de dire « fini »

```bash
rm -rf backend/target && (cd backend && mvn -o verify)          # ArchUnit, Checkstyle, BDD, JaCoCo ≥ 96 % par classe
(cd frontend && npm run verifier)                                 # lint, types, Vitest + couverture
docker compose up -d --build --wait && docker compose --profile e2e run --rm e2e
(cd infra/terraform && terraform init -backend=false && terraform validate && terraform test)
```

Jamais Maven et navigateurs en même temps ; ne pas éditer `backend/` pendant un `verify`. Aucun push ni fusion sans demande.
