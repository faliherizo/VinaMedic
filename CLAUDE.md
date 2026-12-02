# VinaMedic — antibiogouvernance (Vina IT Solution inc.)

Solution SaaS **multi-organisme et multilingue** de **gestion des antibiotiques** (antibiogouvernance) : dépistage des
opportunités d'intervention à partir des données de pharmacie, de microbiologie et d'admission, alertes, listes de travail,
interventions et notes évolutives signées, consommation (DDD, DOT, LOT), antibiogrammes cumulés et rapports.

Premier appel d'offres visé : **SQCN-SRI-2026-5126-01**, Santé Québec — CISSS de la Côte-Nord ; dépôt par le SEAO le
**17 décembre 2026 à 13 h 30** ; adjudication au **plus bas prix conforme** sur une grille OUI/NON de 85 critères ; contrat de 3 ans.
Deux critères sont **bloquants** pour un produit neuf (DV-1.2 : 3 ans en production ; DV-4.1 : certification TGV) : la décision de
soumissionner relève de la direction ([validation, §3](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md)).

**Reprendre le travail** : lire d'abord [docs/REPRISE-SESSION.md](docs/REPRISE-SESSION.md) — état, prochaines étapes, dettes
héritées. CI/CD dans `.github/workflows` (`ci`, `devsecops` et ses gabarits, `intrusion`, `perf`, `tls`) ; infrastructure AWS
ca-central-1 dans [`infra/`](infra/README.md) (`terraform test` à fournisseurs simulés) ; site vitrine = route publique `/vitrine`
du client React, pas un site séparé.

Ces règles s'ajoutent aux standards globaux de `~/.claude/CLAUDE.md` et les précisent pour ce dépôt. En cas de doute,
**l'appel d'offres fait foi sur le besoin**, **les ADR font foi sur la solution**. Références de l'appel d'offres :
`DV-x.y` critère du **Devis** (grille de conformité, numéro normalisé), `RG-x.yy` clause de la **Régie**, `CT-x.yy` clause du
**Contrat**, `FS-x` **Formulaire** de soumission ; exigences dérivées `EF-xx` (fonctionnelles), `ENF-xx` (non fonctionnelles).

VinaMedic est issu du socle de la plateforme PCI (prévention et contrôle des infections) : paquet `ca.vinaitsolution.vinamedic`,
préfixes `VINAMEDIC_` et `vinamedic_`. Les neuf modules propres à PCI (surveillance, éclosion, exposition, précaution, alerte,
événement, mortalité, transmission, analytique) **ne font pas partie** de VinaMedic ; n'y faites pas référence et ne les recréez pas
sous un autre nom sans passer par l'architecture de la solution.

## Lire avant d'écrire du code

| Sujet | Document |
|---|---|
| **Validation de l'appel d'offres (à lire en premier)** | [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md) |
| Index de toute la documentation | [docs/README.md](docs/README.md) |
| Besoin métier, acteurs, processus | [synthèse](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/01_synthese_besoins_metier.md) · [périmètre et acteurs](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/02_perimetre_acteurs_processus.md) |
| Exigences et traçabilité des 85 critères | [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/05_matrice_tracabilite.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/05_matrice_tracabilite.md) |
| Architecture de la solution (modules cibles) | [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md) |
| Référentiels dynamiques (aucune référence figée) | [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/08_referentiels_dynamiques.md) |
| MCD | [docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/03_mcd_global.md](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/03_mcd_global.md) |
| Architecture logicielle du code, contrat d'API, portes | [docs/architecture/02-architecture-logicielle.md](docs/architecture/02-architecture-logicielle.md) |
| **Où va chaque classe** | [docs/architecture/06-guide-ddd-clean-cqrs.md](docs/architecture/06-guide-ddd-clean-cqrs.md) |
| Normes de développement | [docs/normes/04-normes-de-developpement.md](docs/normes/04-normes-de-developpement.md) |
| Décisions | [docs/adr/](docs/adr/README.md) |
| Vocabulaire | [docs/glossaire.md](docs/glossaire.md) |

Le dossier d'analyse (`docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/`) est la référence du besoin : on ne le modifie pas pour le faire concorder avec le code.

## Structure du dépôt

| Dossier | Contenu |
|---|---|
| `backend/` | Java 25, Spring Boot 4.1, Maven. Monolithe modulaire, paquet racine `ca.vinaitsolution.vinamedic` |
| `frontend/` | React 19, TypeScript strict, Vite, TanStack Query, react-i18next, React Router |
| `e2e/` | Playwright + axe-core, projet séparé ; données de test en JSON (`e2e/donnees/*.json`) validées par `e2e/src/donnees.ts` |
| `perf/` | Projet JMeter autonome : plans générés, CSV, verdict SLO lu dans `docs/performance/sli-slo-sla.md` ([README](perf/README.md)) |
| `pentest/` | Tests de pénétration de la pile locale (chaque route de l'OpenAPI, client, MLLP), `node:test` ([README](pentest/README.md)) |
| `docker/`, `docker-compose.yml` | PostgreSQL (rôle applicatif soumis à la RLS), Keycloak et annuaire de démonstration, bac à sable Entra ID |
| `docs/` | Dossier d'analyse de l'appel d'offres, architecture, normes, ADR, sécurité, performance, exploitation, OpenAPI |
| `scripts/` | Conversion des PDF de l'appel d'offres, matrice de traçabilité, BPMN (Python) |

## Commandes

Ports locaux : PostgreSQL **55436**, API **8091** (mesure), **8092** (E2E), client **5181** ; pile conteneurisée : API **8103**,
client **5186**.

```bash
docker compose up -d postgres                                   # base locale
cd backend  && ./mvnw verify                                    # Checkstyle + tests + ArchUnit + portes JaCoCo
cd backend  && ./mvnw verify -Dopenapi.regenerer=true           # régénère docs/api/openapi.json
cd backend  && ./mvnw -Ppitest verify                           # mutation (PIT)
cd backend  && ./mvnw spring-boot:run -Dspring-boot.run.profiles=local
cd backend  && outils/jeton-dev.sh [tenant] [permissions]       # jeton HS256 de développement (profil local)
cd frontend && npm run verifier                                 # ESLint (frontières) + tsc + tests + couverture
cd frontend && VITE_JETON_DEVELOPPEMENT=$(../backend/outils/jeton-dev.sh) npm run dev
cd e2e      && npm install && npx playwright install && npm test
docker compose up -d --build                                    # application complète : base, API 8103, client 5186 (ADR 0010)
docker compose --profile e2e run --rm e2e                       # E2E contre la pile conteneurisée (base de démonstration)
perf/outils/generer-donnees && perf/outils/generer-plans        # CSV et plans JMeter (déterministes)
VINAMEDIC_PROFILS=local,perf VINAMEDIC_BASE=vinamedic_perf docker compose --profile perf run --rm perf mt04 10 120   # tir JMeter
cd pentest && npm ci && npm test                                # tests de pénétration de la pile locale (jamais un environnement client)
cd pentest && VINAMEDIC_PENTEST_API=http://127.0.0.1:9 node --test --test-only tests/*.test.ts   # chargement seul, sans pile
python3 scripts/construire_matrice_tracabilite.py               # régénère la matrice des 85 critères
```

- Liquibase : un changelog par module (`backend/src/main/resources/db/changelog/<module>/`), changeset publié jamais modifié,
  contexte `demo` (profil local) pour les données d'exemple ; **aucune donnée client versionnée**.
- Tenant de démonstration local : `0f3c2b1a-0000-4000-8000-00000000d3a0` (types NAM, DOSSIER, NAS inactif).
- Connexion locale : page `/connexion`, profils de démonstration de `application-local.yml`
  ([guide](docs/connexion-demonstration.md), ADR 0018) ; les E2E ouvrent la session par la fixture `e2e/src/session.ts`.

## Architecture — règles non négociables

1. **Un module = un contexte métier.** Socle livré : `commun`, `locataire` (console de la plateforme, superadmin), `identite`,
   `referentiel`, `organisation`, `configuration`, `audit`, `retention`, `portabilite`, `notification`, `incident`, `integration`,
   `patient`, `parcours`, `laboratoire`. Antibiogouvernance à bâtir : `pharmacie`, `microbiologie`, `consommation`, `decision`,
   `suivi`, `intervention`, `rapport` ([architecture de la solution §3](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md)).
2. **Une responsabilité = un paquet** ([ADR 0002](docs/adr/0002-ddd-clean-architecture-paquets.md)) :
   ```
   <module>/domaine/{entite, valeur, evenement, exception, service, politique, fabrique, port}
   <module>/application/{commande, commande/gestionnaire, requete, requete/gestionnaire, vue, critere, validator, port, mappeur}
   <module>/infrastructure/{persistance/{adaptateur, depot, enregistrement, jpa, mappeur, sql}, <externe>/adaptateur, securite, evenement,
                            proprietes, config}
   <module>/api/{controller, dto, mappeur, traducteur}
   frontend <module>/{domaine/{modele, regle, erreur}, application/{port, cas-utilisation, cle},
                      infrastructure/{http, dto, mappeur}, ui/{page, modale, composant}}
   ```
3. **Dépendances vers l'intérieur** : `api → application → domaine` ; `infrastructure → application → domaine`. Le domaine
   n'importe ni Spring, ni Jackson, ni JDBC, ni Jakarta ; l'application n'importe aucun cadriciel.
4. **CQRS** ([ADR 0003](docs/adr/0003-cqrs-sans-event-sourcing.md)) : commande = record + `…Gestionnaire.traiter` ; requête = lecture
   d'une vue par un port `…Lecture`, jamais d'agrégat.
5. **Isolation des modules** : un module ne dépend d'un autre que par ses `application.port`, `application.vue` et
   `domaine.evenement` ; un événement publié n'expose que des types neutres (UUID, texte).
6. **Horloge, identifiants, aléatoire injectés** (`Horloge`, `GenerateurIdentifiant`).
6 bis. **Persistance** ([ADR 0009](docs/adr/0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md)) : nouveaux adaptateurs en
   **Spring Data JPA + Hibernate** (entités `…Jpa` en infrastructure, interfaces `…Depot`, adaptateur transactionnel qui
   appelle `PorteeLocataire`, `ddl-auto: none`) ;
   modules livrés en `JdbcClient` jusqu'à leur migration.
7. **Objets valeur** plutôt que primitifs ; records immuables ; exceptions métier à `code` stable ; erreurs RFC 9457.
8. **Sécurité en refus par défaut** : toute route est déclarée dans `ReglesAcces<Module>` avec sa permission ; le reste est `denyAll`.
   Permissions définies par le code (déclarées par chaque `ReglesAcces#permissions`), rôles définis par le tenant
   ([ADR 0007](docs/adr/0007-permissions-codees-roles-configurables.md)) et **résolues côté serveur à chaque requête** :
   la revendication `permissions` d'un jeton de tenant est ignorée ; une donnée d'installation se filtre par `PorteeUtilisateur`.
9. **Multi-tenant** ([ADR 0004](docs/adr/0004-multi-locataire-base-partagee-rls.md), [ADR 0011](docs/adr/0011-portee-plateforme-et-registre-des-tenants.md)) :
   tenant issu du jeton (revendication `locataire`), jamais d'un en-tête ; tenant **inscrit et actif** au registre, sinon 401 ;
   console de l'éditeur = jeton `portee: plateforme` limité aux permissions `plateforme.*`, portée plateforme réservée au module
   `locataire` ; chaque agrégat porte un `LocataireId`, chaque port de données le reçoit ; chaque table a
   `locataire_id NOT NULL`, clé primaire `(locataire_id, id)`, RLS **forcée** ; chaque adaptateur appelle `PorteeLocataire` ;
   autre tenant → 404.
10. **Aucune référence fonctionnelle figée** ([ADR 0005](docs/adr/0005-configuration-dynamique-par-catalogues.md)) : listes, règles,
    types d'identifiant, formulaires, rôles sont des données du tenant ; le code ne contient que des stratégies sélectionnables.
11. **Renseignements de santé** ([ADR 0006](docs/adr/0006-identifiants-patient-configurables.md)) : valeurs d'identifiant chiffrées
    (AES-GCM, clé par tenant), recherche par empreinte HMAC, affichage masqué, démasquage = permission + motif + consignation
    avant divulgation ; **aucune valeur d'identifiant dans une URL, un journal ou un `toString()`**.
12. **Journalisation** (normes §3.4) : SLF4J ; seul `TraitementErreursController` journalise côté API ; aucun renseignement
    personnel, jeton ni secret ; journal de consultation (preuve) distinct du journal applicatif.
13. **Multi-langue** : fr-CA de référence, en-CA ; textes serveur dans `messages.properties` / `messages_en.properties`, client dans
    `frontend/src/commun/i18n/ressources/*.json` ; parité vérifiée des deux côtés.
14. Ces règles sont **exécutables** (`ArchitectureTest`, `ResidenceTest`, `ConventionsTestsTest`, ESLint `boundaries`,
    `vinamedic/nommage`, `vinamedic/structure-aaa`). Ne jamais affaiblir une règle pour faire passer un build : écrire un ADR.

## Tests — portes bloquantes

| Porte | Seuil |
|---|---|
| Couverture lignes / branches agrégée | ≥ 96 % / ≥ 92 % |
| Couverture par classe (JaCoCo `CLASS`) / par fichier (Vitest `perFile`) | ≥ 96 % lignes |
| Paquets `domaine` | 100 % lignes et branches |
| Mutation (PIT / Stryker) | MSI ≥ 80 % global, ≥ 90 % domaine |
| Intégration | Testcontainers PostgreSQL 17, rôle applicatif réel — **jamais H2** |
| Contrat de port | suite partagée exécutée contre chaque implémentation (doublure **et** adaptateur réel) |

**Cadence des tests lourds (poste partagé : ne pas saturer la machine).**
- **Pendant une série de stories** (consigne du 1er déc. 2026) : stories traitées une à une ; pour chacune, compilation, Checkstyle,
  ArchUnit et essais ciblés seulement (unitaires, intégration, scénarios BDD de la story dans `backend/src/bdd/scenarios/`, un par
  critère EF, refus compris ; Vitest du module touché). La spec e2e est écrite et compilée (`tsc`, `lint`) avec la story.
- **À la fin de la série** : `mvn verify -Dopenapi.regenerer=true` complet, `npm run verifier`, e2e des specs de la série
  + `ecrans.spec.ts` aux 4 largeurs ; puis correctifs un à un, chacun rejoué.
- **Suite E2E complète** (`npm test`, toutes spécifications × 4 largeurs) : **seulement en fin de semaine ou de nuit**, jamais
  à chaque changement ; la signaler comme non exécutée dans le bilan d'une story.
- **Mutation (PIT, Stryker)** et tirs JMeter : même règle — en fin de semaine ou de nuit, ou sur demande explicite.
- Ne jamais laisser tourner un traitement lourd en arrière-plan si l'utilisateur demande une pause.

Tout test suit **Arrange / Act / Assert** (marqueurs explicites, une seule action, `Act & Assert` réservé aux exceptions,
aucune logique). Annoncer les chiffres réels ; une porte non atteinte = livraison incomplète.

## Interface — exigences permanentes

WCAG 2.2 AA / SGQRI 008 3.0 (axe-core à 0 dans chaque état), 390 / 768 / 1280 / 1680 px sans défilement horizontal ni
superposition, cibles ≥ 44 px, aucun libellé en dur, ajout/modification/confirmation en modale native `<dialog>`, listes
paginées côté serveur et client, clés de cache préfixées du tenant. Tout nouvel écran : opérations du rôle dans la
[matrice des opérations par rôle](docs/SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/06_matrice_operations_par_role.md) et entrée dans `e2e/donnees/ecrans.json`.

## Définition de « terminé »

Critère `DV-x.y` et exigence `EF`/`ENF` servis, nommés dans la matrice de traçabilité · conception (séquence, MCD, contrat, grille
OWASP) écrite avant le code · critères couverts par des tests AAA · portes vertes · ArchUnit/ESLint à 0 · OpenAPI
(`docs/api/openapi.json`), ligne SLO (`docs/performance/sli-slo-sla.md`), matrice d'accès du pentest
(`pentest/donnees/matrice-acces.json`) et plan JMeter à jour · ADR si décision structurante (à partir de 0039) · revue par le
sous-agent [`gardien-architecture`](.claude/agents/gardien-architecture.md).

<!-- gitnexus:start -->
# GitNexus — Code Intelligence

This project is indexed by GitNexus as **vinamedic** (4329 symbols, 10711 relationships, 342 execution flows).

> Index stale? Run `node .gitnexus/run.cjs analyze --index-only` from the project root — it auto-selects an available runner. No `.gitnexus/run.cjs` yet? Bootstrap with `npx`, `bunx`, or `pnpm dlx` — e.g. `bunx gitnexus@latest analyze` (npm 11 npx crash; #1939).

## Always Do

- **MUST run impact before editing.** Use `impact({target: "symbolName", direction: "upstream"})` or `node .gitnexus/run.cjs impact "symbolName" --direction upstream --repo .`; report callers, processes, and risk. Never substitute grep for graph analysis.
- **MUST analyze graph changes before committing.** Use `detect_changes({scope: "all"})` (MCP) or `node .gitnexus/run.cjs detect-changes --scope all --repo .` (CLI fallback). `partial: true` or `truncated: true` is not a clean check — a zero means unseen, not unaffected; re-run it. For regression review: `detect_changes({scope: "compare", base_ref: "main"})` or `node .gitnexus/run.cjs detect-changes --scope compare --base-ref "main" --repo .`.
- MUST warn on HIGH/CRITICAL `risk` pre-edit; never use `riskSharedAxes` to waive a HIGH/CRITICAL `risk` warning. Compare File/symbol: MCP File omits axes; Graph-RAG expands File.
- **MUST treat `risk: UNKNOWN` as unresolved, not as low.** An empty caller set is not evidence the symbol is unused — it can also mean the callers are not resolvable by the index (plain-object property access, dynamic dispatch, cross-language calls). `impact` pairs `UNKNOWN` with a `riskNote` saying so. Confirm with a text search before treating the symbol as safe to change or delete; do not proceed on the strength of a zero.
- **MUST use `query({search_query: "concept"})` for concepts/flows, `context({name: "symbolName"})` for a named symbol, or `impact` for blast radius, on read-only callers, dependencies, imports, or execution flow.** Graph first; text search only for empty/`UNKNOWN`/literals.
- For security review, `explain({target: "fileOrSymbol"})` lists taint findings (source→sink flows; needs `analyze --pdg`).

## Never Do

- NEVER edit a function, class, or method before MCP/CLI impact analysis.
- NEVER ignore HIGH or CRITICAL risk warnings from impact analysis, and never read `UNKNOWN` as an all-clear — it means the walk could not answer, which is the one verdict that requires confirming by other means.
- NEVER rename symbols with find-and-replace — use `rename` which understands the call graph.
- NEVER commit before MCP/CLI graph change analysis.

## Resources

| Resource | Use for |
| --- | --- |
| `gitnexus://repo/vinamedic/context` | Codebase overview, check index freshness |
| `gitnexus://repo/vinamedic/clusters` | All functional areas |
| `gitnexus://repo/vinamedic/processes` | All execution flows |
| `gitnexus://repo/vinamedic/process/{name}` | Step-by-step execution trace |

## CLI

| Task | Read this skill file |
| --- | --- |
| Understand architecture / "How does X work?" | `.claude/skills/gitnexus-exploring/SKILL.md` |
| Blast radius / "What breaks if I change X?" | `.claude/skills/gitnexus-impact-analysis/SKILL.md` |
| Trace bugs / "Why is X failing?" | `.claude/skills/gitnexus-debugging/SKILL.md` |
| Rename / extract / split / refactor | `.claude/skills/gitnexus-refactoring/SKILL.md` |
| Tools, resources, schema reference | `.claude/skills/gitnexus-guide/SKILL.md` |
| Index, status, clean, wiki CLI commands | `.claude/skills/gitnexus-cli/SKILL.md` |

<!-- gitnexus:end -->
