# Rapport des tests de pénétration — socle hérité de VinaMedic

> **À lire d'abord (27 novembre 2026).** Ce rapport décrit les tirs des 22 au 26 novembre 2026 contre la **plateforme d'origine**
> dont VinaMedic reprend le socle. Il est conservé comme preuve des correctifs du socle (C-1 à C-10, E-01 à E-19), qui sont dans le
> code repris. Les constats qui touchaient des modules non repris (décès et mortalité, précautions, portages, expositions, rapports
> d'événements, taux ventilés, transmissions) n'ont plus d'objet ; les essais correspondants ont été retirés de
> [`pentest/`](../../pentest/README.md). **Aucun tir n'a encore été joué contre VinaMedic** : le prochain fera foi et remplacera ce
> rapport ; il devra viser les exigences de sécurité de l'appel d'offres SQCN-SRI-2026-5126-01 (DV-4.2 à DV-4.23, voir
> l'[architecture de sécurité](../SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/10_securite.md)).

| | |
|---|---|
| Système éprouvé | Plateforme d'origine, socle de VinaMedic (API Spring Boot, client React servi par nginx, écouteur HL7 MLLP), pile conteneurisée locale |
| Version | branche `develop`, commit `8395aac` plus les changements non commités du 21–22 novembre 2026 (correctifs de ce rapport) |
| Dates des tirs | 22 novembre 2026, 05 h 50 à 08 h 10 (UTC) ; tir final à 07 h 41 |
| Outillage | suite maison [`pentest/`](../../pentest/README.md) (Node 22, sans dépendance) · OWASP ZAP 2.16.1 · Trivy 0.58.1 |
| Référentiels | OWASP Top 10 (2021), OWASP API Security Top 10 (2023), OWASP ASVS 4.0.3 niveau 2 |
| Exigences visées | Sécurité, authentification, autorisations, hébergement en conteneurs, confidentialité des renseignements de santé (appel d'offres de la plateforme d'origine) |

## 1. Verdict

> Les sections 1 à 7 décrivent le tir du **22 novembre 2026**. Le tir enrichi du **24 novembre 2026** (§ 8) a trouvé **18 écarts ouverts**
> (E-01 à E-19, **tous corrigés** — E-01 à E-18 au rejeu du 26 novembre 2026, E-19 le même jour) et cinq constats de version (V-1 à V-5) : mis à jour le 26 novembre 2026 (Trivy à rejouer de nuit).
> Couverture par catégorie : [matrice](matrice-couverture-tests-penetration.md).

**Chaque route de l'API et chaque page du client a été attaquée ; aucune vulnérabilité exploitable ne subsiste au tir final.**

| Contrôle | Portée | Résultat final |
|---|---|---|
| Suite de pénétration (7 familles d'attaques) | les **182 opérations** de l'OpenAPI, le client Web, le port MLLP | **3 467 essais sur 3 467 réussis**, 0 échec |
| OWASP ZAP, API (balayage passif **et actif**, authentifié) | 205 URL importées de l'OpenAPI, 542 URL explorées | **0 alerte « FAIL »**, 0 erreur serveur ; 2 avertissements sans portée de sécurité (§ 4.2) |
| OWASP ZAP, client Web (balayage passif) | 6 URL | **0 alerte « FAIL »** ; 5 avertissements informatifs ou faux positifs (§ 4.2) |
| Trivy, images livrées | `vinamedic-api`, `vinamedic-web-demo` : système et dépendances Java / JavaScript | **0 vulnérabilité HIGH ou CRITICAL**, **0 secret** embarqué |
| Tests automatisés ajoutés au dépôt | non-régression de chaque constat | tests unitaires, d'intégration et de la suite pour les 10 constats (§ 3), verts |
| Portes de qualité du dépôt (tir final) | `./mvnw verify`, `npm run verifier` | 3 108 tests et tous les scénarios BDD verts ; couverture 99,93 % des lignes, 97,22 % des branches, chaque classe ≥ 96 % ; client : 890 tests, 100 % des lignes |

Les tirs ont d'abord **trouvé sept défauts réels**, et la revue du code trois autres (§ 3). Chacun a été corrigé dans le code, couvert
par un test qui échouait avant le correctif, puis vérifié par un nouveau tir complet. Les chiffres ci-dessus sont ceux du tir final, après correctifs.

## 2. Périmètre, règles d'engagement et méthode

**Cible.** La pile locale `docker compose up -d --build` (API sur 8103, client sur 5186, MLLP sur `127.0.0.1:25753`, PostgreSQL 17 avec
sécurité au niveau des lignes forcée), profil Spring `local` avec le jeu de démonstration. **Aucun environnement d'un client n'a été
visé.** Les écritures d'attaque ont visé un tenant voisin de démonstration, utilisé comme bac à sable.

**Attaquants simulés.** Les attaques ont été jouées avec les profils suivants :
- un anonyme, sans jeton ;
- un faussaire de jetons ;
- un utilisateur authentifié **sans rôle** ;
- un utilisateur qui **revendique** toutes les permissions dans son jeton ;
- l'administrateur d'un **autre tenant** (le même sujet, affecté aux deux organisations) ;
- un opérateur de la console plateforme ;
- un système source hostile sur le port HL7.

**Méthode.** Trois sources indépendantes :

1. **Suite maison, exhaustive par construction.** L'inventaire des cibles est **lu dans `docs/api/openapi.json`** : une route ajoutée est
   attaquée au tir suivant sans écrire de test. Les familles d'attaques et ce qu'elles vérifient :

   | Famille | Essais | Ce qui est vérifié |
   |---|---:|---|
   | 01 — Authentification | 1 620 | chaque opération, sans jeton puis avec 8 jetons falsifiés : autre secret, `alg: none`, charge modifiée après signature, expiré, sans sujet, tenant jamais inscrit, tenant illisible, texte arbitraire. Attendu : **401**. |
   | 02 — Autorisation | 536 | sujet sans rôle, permissions revendiquées dans le jeton, jeton de plateforme sur une route de tenant et l'inverse. Attendu : **403**. |
   | 03 — Isolation des tenants | 16 | lecture, écriture et démasquage par identifiant exact depuis l'autre tenant ; tenant imposé par en-tête (4 variantes) ou paramètre ; affectation de masse de `locataireId`. Attendu : **404** et aucun changement de tenant. |
   | 04 — Injections | 1 135 | SQL (tautologie, requête empilée, `UNION`), XSS, traversée de chemin, JNDI (Log4Shell), octet nul et chaîne de 20 000 caractères, dans chaque paramètre de requête, de chemin et champ texte de corps ; JSON malformé ; lien `javascript:` ; trame HL7 piégée. Attendu : aucun **5xx**, aucune fuite (pile, SQL, classe, chemin), aucun écho exécutable. |
   | 05 — Configuration | 38 | en-têtes de l'API, de chaque type de page du client et des réponses de l'API relayées (sans doublon) ; erreurs RFC 9457 sans fuite ; CORS ; méthodes TRACE, PUT, DELETE, PATCH ; points de l'Actuator ; fichiers sensibles ; cartes de source. |
   | 06 — MLLP | 6 | écoute limitée à la boucle locale ; trames hostiles et démesurées ; état de l'API après l'attaque. |
   | 07 — Limites | 116 | corps de 12 Mo, page démesurée ou négative, JSON imbriqué sur 10 000 niveaux, 200 requêtes concurrentes ; chaîne de requête mal formée sur les 75 routes de lecture ; octet nul dans chaque paramètre lu (36 routes). |
2. **OWASP ZAP.** `zap-api-scan` (règles passives et **actives** : injections, inclusion de fichiers, SSRF, XXE, traversée…) sur toute
   l'OpenAPI, authentifié comme administrateur du tenant ; `zap-baseline` sur le client.
3. **Trivy.** Vulnérabilités connues (HIGH, CRITICAL) des paquets du système et des bibliothèques Java et JavaScript embarquées ;
   détection de secrets dans les couches des images.

## 3. Constats et corrections

Sept défauts relevés pendant les tirs (C-1 à C-7) et trois par la revue du code (C-8 à C-10) ; tous corrigés, tous couverts par un test
de non-régression.

| # | Constat (source) | Gravité | Correction | Preuve de non-régression |
|---|---|---|---|---|
| C-1 | Un jeton **bien signé mais sans sujet** était accepté comme authentification (403 au lieu de 401) ; l'accès restait refusé faute de rôle, mais une session anonyme existait. Concernait aussi la production (décodeur OIDC avec `sub` par défaut). (suite, famille 01, 180 essais) | Moyenne | `ValidateurSujet` ajouté aux **trois** chaînes de validation des jetons (développement, royaume de démonstration, OIDC de production), sur la revendication configurée (`sub` ou `preferred_username`). | `ValidateurSujetTest`, `SecuriteTest.doitRejeterUnJetonSansSujet` |
| C-2 | **Octet nul dans un corps JSON** : PostgreSQL le refuse, la demande finissait en **500** (`POST /analytique/exercices`, champ `nom`). (suite, famille 04) | Faible (déni ponctuel, pas de fuite) | Module Jackson `TexteSansCaractereNul` : refus à la lecture de **tout** texte de **tout** corps, réponse 400 `commun.requete.illisible`. | `TexteSansCaractereNulTest`, `SecuriteTest.doitRefuserUnCaractereNulDansUnTexteSansErreurServeur` |
| C-3 | **Octet nul dans un paramètre de requête** : même effet (500), par exemple sur `/audit/consultations?acteur=`. (ZAP, actif) | Faible | Pare-feu `StrictHttpFirewall` : aucune valeur de paramètre avec un caractère nul, sur toutes les routes ; refus rendu en RFC 9457 (400). | `SecuriteTest.doitRefuserUnCaractereNulDansUnParametreSansErreurServeur`, `TraitementErreursControllerTest` ; suite, famille 07 (36 routes) |
| C-4 | **Chaîne de requête mal formée** (paramètre sans nom, `?=x`) : Tomcat lève `InvalidParameterException`, rendue en **500** sur 14 listes. (ZAP, actif, 35 réponses) | Faible | Exception traduite en 400 `commun.requete.illisible`. | `TraitementErreursControllerTest` ; suite, famille 07 (75 routes) |
| C-5 | **Patient d'un autre tenant** : `GET /patients/{id}/sejours` et `/precautions` répondaient **200 avec une liste vide** au lieu de 404. Aucune donnée ne fuyait, et la réponse était identique pour un identifiant inexistant, donc pas d'oracle d'existence. Mais la règle du dépôt (« autre tenant → 404 ») n'était pas respectée. (suite, famille 03) | Faible | Existence du patient exigée dans le tenant avant la lecture (`ListerSejoursGestionnaire`, `ListerPrecautionsGestionnaire`) : 404 `parcours.patient-introuvable` ou `precaution.patient-introuvable`. | `CommandesParcoursTest`, `CommandesPrecautionTest`, `SejoursControllerTest.doitTaireLesSejoursDUnPatientDUnAutreTenant`, `PrecautionControllerTest.doitIsolerLesPrecautionsDeChaqueTenant` |
| C-6 | **Dépendances vulnérables** : Tomcat 11.0.24 (**4 CVE critiques**), Jackson 3.1.5 et 2.21.5 (5 CVE élevées) dans l'API ; paquets Alpine de l'image nginx en retard (1 CVE critique, 56 élevées : curl, OpenSSL, expat, musl…). (Trivy) | Élevée | Tomcat 11.0.25, Jackson 3.1.7 et 2.21.7 (propriétés du `pom.xml`, en avance sur Spring Boot 4.1.1) ; `apk upgrade` à la construction de l'image du client, exécutée ensuite par l'utilisateur non privilégié. | Trivy : 0 HIGH/CRITICAL sur les deux images (`npm run trivy`) |
| C-7 | **En-têtes de sécurité perdus** sur les fichiers statiques et `index.html` : un `add_header` placé dans une `location` nginx annule ceux du serveur (pas de Permissions-Policy). **Isolation d'origine absente** (COOP, CORP, COEP : avertissement Spectre). (ZAP, 14 alertes) | Faible | En-têtes regroupés dans `vinamedic-en-tetes-securite.conf`, inclus au serveur **et** dans chaque `location` ; COOP, CORP et COEP ajoutés au client et à l'API ; Permissions-Policy élargie. | `SecuriteTest.doitIsolerChaqueReponseParOrigine` ; suite, famille 05 (API, 3 types de page, scripts) ; E2E de tous les écrans à 1280 px : 123/123 |

La revue de conformité du code (sous-agent `gardien-architecture`, lancée après les tirs) a relevé trois autres défauts. Les tirs ne
pouvaient pas les voir : il faut deux utilisateurs de portées différentes dans un même tenant, ou plus de 200 valeurs distinctes. Ils
ont été corrigés de la même façon.

| # | Constat (source) | Gravité | Correction | Preuve de non-régression |
|---|---|---|---|---|
| C-8 | **Fuite de portée, ST-18** : le détail des réadmissions révélait le séjour et l'installation de réadmission même quand cette installation est hors de la portée de l'utilisateur (revue). | Moyenne | La réadmission reste **comptée** (taux régional), mais son lieu est **masqué** hors portée (`ReadmissionVue.masquee`) ; l'écran affiche « Hors de votre portée ». | `CalculerReadmissionsTest.doitMasquerLeLieu…`, `ReadmissionsControllerTest.doitTaireLeLieuDUneReadmission…` (utilisatrice limitée à Hull, ADT réel), `PageReadmissions.test` |
| C-9 | **En-têtes en double sur `/api/`** relayé par nginx, introduits par C-7 : chaque en-tête de sécurité partait deux fois, avec deux Permissions-Policy différentes (revue). | Faible | `proxy_hide_header` sur la copie de l'API : un seul exemplaire, une seule politique. | suite, famille 05 (« une réponse de l'API relayée porte chaque en-tête une seule fois ») |
| C-10 | **Total du rapport ST-19 sous-estimé** au-delà de 200 valeurs distinctes : il sommait une répartition bornée (revue). Défaut d'exactitude, sans exposition ; le paramètre `champ` n'était pas borné non plus (OWASP API4). | Faible | Total pris du dénombrement complet ; `champ` limité au format des codes de champ `[a-z0-9-]{1,40}` ; index `evenement_rapport_ix` et `sejour_sortie_ix` ajoutés pour les nouveaux filtres. | `RapporterEvenementsTest` (total 250 distinct de la répartition, champ de 41 caractères refusé) |

Défauts de l'outillage d'essai, corrigés sans changer la plateforme :
- la mise en place de la famille 03 envoyait un NAM au mauvais format (400 légitime de l'API) ;
- `fetch` de Node ne sait pas émettre `TRACE` (envoi par `node:http`) ;
- l'Actuator public expose les **noms** des sondes (`liveness`, `readiness`), sans composant ni détail, ce que le test admet désormais
  explicitement.

## 4. Résultats détaillés

### 4.1 Suite de pénétration (tir final)

| Famille | Réussis | Échoués |
|---|---:|---:|
| 01 — Authentification de chaque route | 1 620 | 0 |
| 02 — Autorisation de chaque route | 536 | 0 |
| 03 — Isolation des tenants | 16 | 0 |
| 04 — Injections dans les paramètres et les corps | 1 135 | 0 |
| 05 — Configuration de sécurité | 38 | 0 |
| 06 — Port MLLP | 6 | 0 |
| 07 — Limites de ressources | 116 | 0 |
| **Total** | **3 467** | **0** |

Opérations couvertes, par portée :
- **154** de tenant ;
- **24** de console plateforme ;
- **2** de session (configuration de session, aide publiée) ;
- **2** de démonstration, présentes **uniquement** en profil `local` (§ 5) ;
- soit 88 `GET`, 93 `POST` et 1 `PUT`.

### 4.2 OWASP ZAP (tir final)

| Cible | PASS | FAIL | Avertissements restants | Analyse |
|---|---:|---:|---|---|
| API | 114 | 0 | « Unexpected Content-Type » (1) | `POST /portabilite/exports` rend une archive `application/zip` : c'est le format attendu de l'export de portabilité. |
| | | | « ZAP is Out of Date » (1) | Version de l'outil ; sans rapport avec la cible. |
| Client Web | 62 | 0 | « Timestamp Disclosure » (13) | Constantes numériques du code minifié (graines de hachage des bibliothèques), pas des horodatages du serveur : faux positif. |
| | | | « Suspicious Comments » (1) | Le mot `select` dans le code minifié : faux positif. |
| | | | « Storable and Cacheable Content » (5) | Voulu : fichiers fingerprintés de `/assets/`, immuables. `index.html` est servi en `no-cache` et l'API en `no-store`. |
| | | | « Modern Web Application » (3) | Information : l'application est une page unique. |
| | | | « ZAP is Out of Date » (1) | Version de l'outil. |

Avant les correctifs C-3, C-4 et C-7, ZAP relevait 35 réponses 500, 14 alertes d'isolation d'origine et 4 Permissions-Policy absentes.
Au tir final, il n'en relève plus aucune.

### 4.3 Trivy (tir final)

| Image | HIGH | CRITICAL | Secrets |
|---|---:|---:|---:|
| `vinamedic-api:local` | 0 | 0 | 0 |
| `vinamedic-web-demo:local` | 0 | 0 | 0 |

Avant le correctif C-6, Trivy relevait 10 HIGH et 4 CRITICAL dans `vinamedic-api`, puis 56 HIGH et 1 CRITICAL dans `vinamedic-web-demo`.

## 5. Pourquoi la plateforme est hautement sécurisée

La sécurité ne repose pas sur un contrôle unique : chaque couche suppose que la précédente peut céder. Les tirs ont éprouvé chacune
d'elles **séparément**.

| Défense | Mécanisme | Preuve apportée par les tirs |
|---|---|---|
| **Refus par défaut** | Toute route est déclarée avec sa permission (`ReglesAcces<Module>`) ; le reste est `denyAll`. Une route oubliée est refusée, jamais ouverte. | 01 et 02 : 2 156 essais, aucune route servie sans jeton valide ni permission. ZAP : chemins inventés (`/api/v1/<nombre>`) → 403. |
| **Authentification par jeton signé** | Signature, algorithme imposé, expiration, émetteur, sujet obligatoire, tenant **inscrit et actif**. En production : clés publiques du fournisseur d'identité (OIDC), aucun secret partagé. | 01 : 8 falsifications × 180 opérations → 401. |
| **Permissions résolues côté serveur** | Les permissions sont calculées à chaque requête à partir des rôles du tenant ; celles revendiquées dans le jeton sont **ignorées**. | 02 : un jeton qui revendique toutes les permissions, sans rôle, est refusé partout (403). |
| **Isolation des tenants** | Le tenant vient **du jeton seulement**, jamais d'un en-tête ou d'un paramètre. Chaque table a `locataire_id` et une **sécurité au niveau des lignes (RLS) forcée** ; le rôle applicatif est soumis à la RLS ; chaque adaptateur fixe la portée du tenant. | 03 : identifiants exacts d'un autre tenant → 404 ; 4 en-têtes et 1 paramètre forgés sans effet ; `locataireId` injecté dans un corps, ignoré. |
| **Séparation plateforme / tenant** | Jeton de console (`portee: plateforme`) limité aux permissions `plateforme.*` et au module `locataire` ; jeton de tenant refusé sur la console. | 02 : refus croisés sur les 24 opérations de plateforme et les 154 de tenant. |
| **Renseignements de santé** | Identifiants patient chiffrés (AES-GCM, clé par tenant), recherche par empreinte HMAC, affichage masqué ; démasquage = permission + motif + consignation **avant** divulgation ; aucune valeur d'identifiant dans une URL, un journal ou un `toString()`. | 03 : démasquage depuis un autre tenant → 404. 04 : aucune réponse n'a renvoyé de valeur chiffrée ni de trace. |
| **Entrées validées aux frontières** | Objets valeur et validateurs par commande ; SQL **toujours paramétré** : requêtes en constantes dans des classes `…Sql` dédiées, à paramètres nommés, ou JPA. La concaténation de
valeurs est proscrite par les normes de développement ; aucune règle automatique ne la détecte encore ; textes sans caractère nul ; chaînes mal formées refusées ; corps borné. | 04 : 1 135 charges, aucun 5xx, aucune fuite. ZAP actif (injections SQL, XSS, SSRF, XXE, inclusion…) : 0 FAIL. |
| **Erreurs sans fuite** | Format RFC 9457 unique, codes stables, aucun détail d'implémentation ; un seul point journalise côté API, sans renseignement personnel ni jeton. | 05 : erreurs sans pile ni SQL ; motifs de fuite vérifiés sur chaque réponse de 04. |
| **Navigateur verrouillé** | CSP stricte (aucun script ni style en ligne, aucune source externe, `frame-ancestors 'none'`, `object-src 'none'`) ; nosniff ; X-Frame-Options DENY ; Referrer-Policy `no-referrer` ; Permissions-Policy fermée ; COOP, CORP, COEP ; pas de CORS ouvert ; pas de cartes de source publiées. | 05 et ZAP : en-têtes présents sur l'API et sur chaque type de page. |
| **Surface réduite** | Actuator limité à la santé sans détail ; métriques Prometheus refusées à un administrateur de tenant ; TRACE, PUT, DELETE et PATCH non servis ; aucune bannière de version ; écouteur MLLP lié à la boucle locale. | 05, 06 : aucun point d'administration exposé ; trames HL7 hostiles → accusé AR, connexion fermée, service intact. |
| **Ressources bornées** | Taille de page plafonnée à 100, corps borné, imbrication JSON refusée. | 07 : 12 Mo, 10 000 niveaux, 200 requêtes concurrentes → refus propres, API disponible. |
| **Chaîne d'approvisionnement** | Images à étapes, exécutées par un utilisateur non privilégié, sans secret ; dépendances à jour des correctifs. | Trivy : 0 HIGH/CRITICAL, 0 secret. |
| **Règles exécutables** | Architecture, résidence, conventions de tests, frontières ESLint : une régression de structure fait échouer la construction. Les 7 correctifs sont couverts par des tests du dépôt. | `./mvnw verify` et `npm run verifier` verts (§ 7). |

## 6. Limites du tir et risques résiduels

Ce rapport décrit ce qui a été éprouvé et ce qui ne l'a pas été.

- **Profil `local`.** La pile éprouvée est celle de démonstration. Trois éléments n'existent qu'en profil `local` :
  - le secret HS256 **public** de développement, qui sert à forger les jetons d'essai ;
  - les deux routes `/api/v1/developpement/*` de connexion de démonstration (ADR 0018) ;
  - la publication de la documentation de l'API.
  
  Le profil de production ne les active pas : décodeur OIDC à clés publiques, profils `local` et `test` exclus. Il faudra le
  **constater** sur l'environnement d'hébergement retenu, par le même tir.
- **Hors du périmètre applicatif** : TLS et en-tête HSTS, réseau, WAF, sauvegardes et hébergement (exigences B.10, à prouver par
  l'hébergeur) ; le fournisseur d'identité lui-même (Keycloak, configuration du royaume) ; le déni de service volumétrique ;
  l'ingénierie sociale.
- **Pas de revue par un tiers.** Ce tir est réalisé par l'équipe qui a conçu la plateforme. Un test d'intrusion par un tiers
  indépendant reste recommandé avant la mise en production chez un client, sur l'environnement d'hébergement.
- **Contrats des ports de mesure.** `MesureReadmissions` et `MesureEvenements` ont chacun une suite de contrat
  (`MesureReadmissionsContrat`, `MesureEvenementsContrat`) exécutée contre une doublure en mémoire et contre l'adaptateur PostgreSQL
  sous RLS : bornes de période et de délai, autre tenant, autre formulaire ou installation, ordre de tri, départage des identifiants
  selon l'ordre du type `uuid` de PostgreSQL, plafond de la répartition (18 tests, tous verts). Le port antérieur `VentilationSejours`
  a reçu la sienne le 24 novembre 2026 (`VentilationSejoursContrat`, 10 tests : valeur de l'axe, autre tenant, patients-jours
  bornés à la période et à l'installation).
- **Avertissements ZAP restants** : informatifs ou faux positifs (§ 4.2), conservés au rapport plutôt que masqués.
- **Cadence.** La suite E2E complète (4 largeurs) et les tests de mutation suivent la cadence de nuit du dépôt. Pour ce tir, les E2E
  ont couvert la connexion, ST-18, ST-19 et tous les écrans à 1280 px (123 sur 123, après l'isolation d'origine C-7), puis, au tir
  final, la connexion, ST-18 et ST-19 (résultats, refus et états d'erreur contrôlés par axe-core) aux 4 largeurs (52 sur 52).

## 7. Reproduire

```bash
docker compose up -d --build
cd pentest
npm test            # rapports/resultats.json : totaux par famille et détail de chaque essai
npm run zap         # rapports/zap/{api,web}.{html,json}
npm run trivy       # rapports/trivy/{vinamedic-api,vinamedic-web-demo}.{json,txt}
```

Les sorties brutes ne sont pas versionnées (`pentest/.gitignore`) ; ce rapport en est la synthèse. À rejouer à chaque version livrée.
La suite lit l'OpenAPI : une nouvelle route est attaquée dès le tir suivant.

## 8. Tir enrichi du 24 novembre 2026

### 8.1 Cible et conditions

- Pile locale déjà en marche, **ni reconstruite ni relancée** : images `vinamedic-api:local` du 24 novembre 23 h 07 UTC et `vinamedic-web-demo:local`,
  base `vinamedic_e2e`, profil `local`. L'image précède la fusion `6593395` de `develop`, mais son contrat OpenAPI est **identique** à celui
  du dépôt (186 opérations, schémas compris) : ST-21 et ST-22 sont bien éprouvées.
- Keycloak (`vinamedic-identite-oidc`) était arrêté. Tir final : 25 novembre 2026, 03 h 54 UTC, 63 s, Node 22.22.0, essais en séquence.

### 8.2 Résultats réellement obtenus

| Famille | Réussis | Échoués | Écarts connus |
|---|---:|---:|---:|
| 01 — Authentification | 1 656 | 0 | 0 |
| 02 — Autorisation | 548 | 0 | 0 |
| 03 — Isolation des tenants | 16 | 0 | 0 |
| 04 — Injections | 1 172 | 0 | 0 |
| 05 — Configuration | 38 | 0 | 0 |
| 06 — Port MLLP (6 essais devenus 21) | 21 | 0 | 0 |
| 07 — Limites (sans l'essai de 200 requêtes concurrentes) | 118 | 0 | 0 |
| 08 — Jetons (nouvelle) | 52 | 0 | 5 |
| 09 — Élévation de privilèges (nouvelle) | 329 | 0 | 1 |
| 10 — Routes récentes (nouvelle) | 31 | 0 | 5 |
| 11 — XSS, redirection, formules (nouvelle) | 48 | 0 | 3 |
| 12 — Protocole et cas limites (nouvelle) | 221 | 0 | 41 |
| **Total : 4 305 essais** | **4 250** | **0** | **55** |

Un « écart connu » est un essai **qui échoue** : son assertion est intacte, il est marqué `todo` (`pentest/src/ecarts.ts`) et compté à
part. 751 essais ajoutés (15 en 06, 736 en 08 à 12). La famille 04 attaque aussi, désormais, les vrais paramètres des routes à objet
lié (`evenements/rapport`, `readmissions`, `parcours/sejours`), que l'inventaire précédent manquait.

**Non exécuté** : ZAP et Trivy (cadence de nuit) ; 200 lectures concurrentes ; essais contre Keycloak en marche ; E2E,
`./mvnw verify`, navigateur réel ; profil de production.

### 8.3 Écarts constatés — tous corrigés au rejeu du 26 novembre 2026

Rejeu complet sur la pile locale reconstruite depuis develop (`00142b7`), base neuve : 4 567 essais, aucun écart connu restant ; les
essais qui constataient les écarts sont redevenus bloquants (`pentest/src/ecarts.ts` vide). E-11 est traité selon la décision du
25 novembre 2026 (archive fidèle, avertissement au manifeste) et son essai vérifie désormais cette décision. Les constats de version
(V-1 à V-5, § 8.4) sont traités par les mises à jour du même jour ; Trivy reste à rejouer de nuit.

Aucune fuite de données entre tenants n'a été observée, et aucun accès n'a été obtenu sans jeton valide.

| # | Gravité | Constat et preuve | Correctif proposé |
|---|---|---|---|
| E-01 | Corrigé | Un utilisateur qui n'a que `identite.administrer` et `identite.lire` s'attribue un rôle portant `patient.identifiant.demasquer` : `POST /acces/utilisateurs/{soi}/attributions` → **201**. Ni `CreerRoleValidator` ni `AttribuerRoleValidator` ne regardent l'acteur. | **Corrigé** ([ADR 0037](../adr/0037-attribution-par-une-autre-personne.md)) : auto-attribution refusée (422), sauf administrateur initial seul utilisateur actif. Essai devenu bloquant, à rejouer sur la pile. |
| E-05 | Corrigé | Jeton signé destiné à une autre application (`aud: autre-application`) → **200**. Les validateurs de `ConfigurationJetonOidc` (production) ne vérifient pas non plus l'audience ; un jeton d'un autre client du même royaume, muni de `locataire`, serait accepté (lu dans le code, non joué en production). | **Corrigé** : audience obligatoire pour les fournisseurs et l'émetteur de l'éditeur ; jamais celle d'une autre application en développement. |
| E-03 | Corrigé | Jeton forgé sans clé, `iss` du fournisseur, clés injoignables → **500** (et pile d'erreurs au journal) au lieu d'un refus. Tout anonyme peut le répéter tant que Keycloak est arrêté ; le décodeur de production suit le même chemin (lu dans le code). | **Corrigé** : clés injoignables → 401 (`DecodeurControle`), jamais 500. |
| E-14 | Corrigé | nginx relaie **tout** `/oidc/` : `/oidc/admin/`, royaume `master`, `/oidc/metrics` (502 : relais tenté, Keycloak arrêté). Le gabarit est celui de l'image de production. La console d'administration elle-même n'a pas pu être atteinte. | **Corrigé** : relais limité au royaume de démonstration et à ses ressources ; le reste de `/oidc/` → 404. |
| E-06 | Corrigé | Jeton signé sans `exp` → **200** : jamais périmé. Exige un fournisseur mal configuré. | **Corrigé** : expiration obligatoire (401 sans `exp`). |
| E-02 | Corrigé | Jeton JWE fabriqué sans clé → **500** : `DecodeurParEmetteur.emetteur` (NPE, `getJWTClaimsSet()` nul). Profils `local` et `test` seulement. | **Corrigé** : charge chiffrée lue comme jeton sans émetteur, puis refusée (401). |
| E-04 | Corrigé | Jeton signé dont le sujet contient un caractère nul → **500** (PostgreSQL). | **Corrigé** : sujet au format d'un sujet inscrit, sinon 401. |
| E-07 | Corrigé | `page=2147483647` → **500** sur 21 listes : `Pagination` calcule `(page - 1) * taille` en `int`, le décalage devient négatif. | **Corrigé** : page bornée à 100 000 (400 sur `page`). Rejoué le 26 novembre 2026. |
| E-08 | Corrigé | Date `±999999999` bien formée → **500** sur 6 lectures (audit, dénominateurs, mortalité, réadmissions, séjours) et à la déclaration d'un décès. | **Corrigé** : années bornées à [1800, 2200] dans les corps JSON et les paramètres (400). Rejoué le 26 novembre 2026. |
| E-09 | Corrigé | `[null]` dans un tableau du corps → **500** sur 5 `POST` (patients, suivis de contacts, laboratoire, versions de définition, règles de workflow). | **Corrigé** : élément nul ignoré dans une liste ou un ensemble du corps ; la validation juge la liste restante (erreur de champ, jamais 500) ; les tables restent admises (champs vides des formulaires). Rejoué le 26 novembre 2026. |
| E-17 | Corrigé | Date de naissance `-999999999-01-01` acceptée (**201**) et enregistrée `-infinity`. Intégrité. | **Corrigé** : même borne que E-08 (date de naissance refusée, 400). Rejoué le 26 novembre 2026. |
| E-10 | Corrigé | Sous-ressources d'un patient d'un autre tenant (`deces`, `portages`, `expositions`, `resultats`) → **200 vide** au lieu de 404. Aucune donnée. Même défaut que C-5. | **Corrigé** : décès, portages, expositions et résultats d'un patient inconnu du tenant → 404 au code du module. Rejoué le 26 novembre 2026. |
| E-11 | Corrigé | Archive de portabilité : `=pentest-formule()` sort sans neutralisation (`identite.utilisateur.csv`), contrairement aux autres exports. Par ailleurs, ceux-ci ne neutralisent pas la tabulation ni le retour en tête (lu dans le code ; un prénom `\t=1+1` est accepté). | **Décision du 25 novembre 2026** : archive fidèle, avertissement au manifeste (`avertissement`) ; les autres exports neutralisent aussi la tabulation et le retour chariot. Rejoué le 26 novembre 2026. |
| E-16 | Corrigé | `retourApresConnexion("/\t/attaquant")` rend une adresse qui se résout vers un autre hôte (navigateurs : tabulation ignorée). Règle prouvée, exploitation en navigateur **non vérifiée**. | **Corrigé** (client) : tout caractère de contrôle dans l'adresse de retour ramène à l'accueil. Rejoué le 26 novembre 2026. |
| E-18 | Corrigé | Corps `application/yaml` accepté (**201**) et rendu YAML : convertisseur apporté par springdoc. YAML piégé refusé (3 essais). Surface inutile. | **Corrigé** : convertisseurs YAML retirés (415). Rejoué le 26 novembre 2026. |
| E-15 | Corrigé | Erreurs du relais `/oidc/` sans CSP. | **Corrigé** : erreur du relais servie par nginx avec la CSP du client. |
| E-13 | Corrigé | `GET /error` public → 500 (`status: 999`), hors RFC 9457 ; aucune fuite. | **Corrigé** : `/error` n'est plus servie en accès direct (401) ; seule la répartition interne ERROR y accède. Rejoué le 26 novembre 2026. |
| E-12 | Corrigé | OpenAPI : deux records `Demande` partagent un schéma ; les paramètres publiés de `evenements/rapport` sont faux. | **Corrigé** : records renommés (`CriteresRapportEvenements`, `CriteresReadmissions`), paramètres publiés un à un. Rejoué le 26 novembre 2026. |
| E-19 | Corrigé | Requête trop longue (plus de 8 Ko de ligne et d'en-têtes, ex. 1 200 paramètres) → **400** rendu par la page d'erreur HTML de Tomcat, hors RFC 9457 ; paramètre illisible lu par une règle d'accès (`ventilation?=x`) → 400 en JSON par défaut de Spring Boot, compté **500** par les métriques HTTP (constaté le 26 novembre 2026 en préparant ST-26). Aucune fuite de version. | **Corrigé** : valve d'erreur de l'hôte Tomcat au format RFC 9457 (`ProblemeConteneurValve`), page `/error` au format RFC 9457 (`ErreurConteneurController`), paramètres illisibles refusés avant la sécurité (`ParametresRequeteFiltre`, compté 400). Vérifié sur un vrai Tomcat (`ErreursConteneurTest`) ; l'exclusion de la règle d'alerte des 5xx est retirée. |

Constats de version V-1 à V-5 : **mis à jour le 26 novembre 2026** (nginx 1.31.7, Tomcat 11.0.29, Spring Security 7.1.3, react-router 8.5.3, Vite 8.3.8, Keycloak 26.8.2 non rejoué) : [matrice § 4](matrice-couverture-tests-penetration.md#4-veille-des-versions-réellement-utilisées).

### 8.4 Traces laissées dans la base d'essai

Tenant voisin : rôles `pt-sauf-*` et `pentest-*`, utilisateurs `pentest-*` et `=pentest-formule()` sans attribution, deux installations
`PENTEST-A/B` (codes fixes, réutilisés) ; quelques patients fictifs par tir, dont certains à la date `-infinity` (E-17). Organisation de
démonstration : patients fictifs, décès déclaré puis retiré. Plateforme : tenant `pentest-jetable`, laissé **suspendu**.

### Rejeux des 25 et 26 novembre 2026

Pile reconstruite, base neuve : 4 597 essais au dernier rejeu, tous réussis, aucun écart connu ; ZAP et Trivy restaient à rejouer de
nuit. Les ajustements de ces rejeux portaient sur des routes de modules non repris dans VinaMedic.
