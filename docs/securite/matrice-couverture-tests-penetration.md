# Matrice de couverture des tests de pénétration

Établie le 24 novembre 2026 pour la suite [`pentest/`](../../pentest/README.md), sur le socle de la plateforme d'origine dont
VinaMedic est issu ; résultats et écarts (E-nn) dans le [rapport](rapport-tests-penetration.md) § 8. **Mise à jour du 27 novembre
2026** : les essais visant les modules non repris (décès, rapport de mortalité, taux ventilés, surveillance, transmissions) ont été
retirés ; la famille 10 vise désormais les sous-ressources d'un usager et le taux de réadmission. Aucun tir n'a encore été joué
contre VinaMedic ; les colonnes « Existant » et « Ajouté » décrivent la suite, pas un résultat.

Légende : **E** test existant (familles 01 à 07, tir du 22 novembre) · **A** test ajouté le 24 novembre (06 complétée, 08 à 12) ·
**NT** non testable ici, avec le motif.

## 1. OWASP Top 10:2025

| Catégorie | Existant | Ajouté | Non testable ici |
|---|---|---|---|
| A01 Contrôle d'accès défaillant (inclut la SSRF) | 02, 03 | 09 : chaque permission est nécessaire (route × permission), portée par installation, auto-attribution refusée (ADR 0037), contournements d'URL et de méthode ; 10 : BOLA sur les sous-ressources de l'usager et le taux de réadmission (E-10) ; 08 : SSRF par `jku`, `x5u`, `iss` | Portée par installation avec des séjours réels : le tenant voisin n'en a pas, le résultat vide est donc une preuve faible ; couvert par les tests d'intégration du dépôt |
| A02 Mauvaise configuration | 05 | 12 : CORS par origines proches, négociation, `/error` (E-13), relais nginx (E-14, E-15), traversées, corps YAML (E-18) | HSTS et TLS : la pile locale est en HTTP ; profil de production absent |
| A03 Chaîne d'approvisionnement | Trivy (`npm run trivy`) | Veille des versions (§ 4) | Trivy non rejoué ce jour (cadence de nuit) ; provenance et signature des images : hors dépôt |
| A04 Défaillances cryptographiques | 03 (démasquage) | 08 (algorithmes et signatures de jeton) | Chiffrement AES-GCM et clés : non observables par l'API ; tests unitaires du dépôt. TLS : hébergeur |
| A05 Injection | 04 | 11 (XSS, formules d'export) ; 12 (JSON, YAML, en-têtes, caractères spéciaux) ; 06 (HL7) ; 04 attaque désormais les paramètres liés (`demande`, `filtres`…) | Exécution d'une XSS dans un navigateur : aucun navigateur dans cette suite, relève des E2E |
| A06 Conception non sécurisée | 07 | 08 (révocation) ; 09 (séparation des pouvoirs) ; 10 (bornes de période des réadmissions) | — |
| A07 Authentification | 01 | 08 : algorithmes, revendications hostiles, confusion de portée, `aud` (E-05), `exp` (E-06), transport, révocation, tenant suspendu | Force brute, inactivité, MFA, PKCE : Keycloak, arrêté dans la pile éprouvée |
| A08 Intégrité des logiciels et des données | 04 | 12 (aucune désérialisation de type, YAML piégé) | Intégrité du journal (chaînage) : tests du dépôt, lecture `audit/configuration/verification` seulement |
| A09 Journalisation et alertes | — | 12 (corrélation jamais reprise si hostile) | Contenu du journal et détection d'accès anormal : lecture des journaux hors de portée d'une suite boîte noire ; tests du dépôt |
| A10 Conditions exceptionnelles | 04, 07 | 08 (E-02 à E-04) ; 12 (E-07 à E-09, E-13) | Panne de la base ou du fournisseur provoquée : interdit, pile partagée. La panne de Keycloak a été **constatée**, pas provoquée (E-03) |

## 2. OWASP API Security Top 10:2023

| Catégorie | Existant | Ajouté | Non testable ici |
|---|---|---|---|
| API1 BOLA | 03 | 09 (installation), 10 (sous-ressources de l'usager, réadmissions) | — |
| API2 Authentification | 01 | 08 | Parcours OIDC réel : Keycloak arrêté |
| API3 Autorisation par propriété | 03 (`locataireId`) | 09 (utilisateur), 10 (usager) : affectation de masse ; 09 : pollution de paramètres | — |
| API4 Consommation de ressources | 07 | 06 (volumes HL7), 08 (jeton 64 Ko), 12 (en-têtes 128 Ko, relais 2 Mo, entiers extrêmes E-07) | Déni de service et 200 lectures concurrentes : exclus ce jour, machine partagée |
| API5 BFLA | 02 | 09 : matrice complète de 182 opérations, HEAD, OPTIONS, surcharge de méthode, console sans chaque permission | — |
| API6 Flux d'affaires sensibles | — | 11 (export de portabilité limité au tenant) | Limitation de cadence de la recherche et du démasquage : aucune exigence chiffrée ; la détection des événements de sécurité est testée dans le dépôt |
| API7 SSRF | — | 08 (clés de jeton), 11 (adresses d'aide), 12 (XXE, YAML) | Seule sortie configurable : relais SMTP, adresse d'exploitation, hors d'atteinte d'un utilisateur ; le dépôt des notes au dossier (D-01) sera à éprouver |
| API8 Mauvaise configuration | 05 | 12 | TLS |
| API9 Inventaire | inventaire lu dans l'OpenAPI | 09 (matrice versionnée), 12 (pile = dépôt ; paramètres publiés, E-12) | — |
| API10 Consommation d'API tierces | — | — | Aucune API tierce appelée ; HL7 entrant couvert par 04 et 06 |

## 3. OWASP ASVS 5.0.0 et WSTG

L'ASVS 5.0.0 (30 mai 2025) remplace la 4.0.3 citée par le premier rapport. Les numéros de chapitre de ce tableau n'ont pas été relus
ligne à ligne dans la norme : à confirmer lors d'une revue ASVS formelle. Le rapprochement est thématique.

| Thème | Tests | Non testable ici |
|---|---|---|
| Encodage, assainissement, injection | 04, 11, 12 | — |
| Validation et logique d'affaires | 07, 10, 12 (E-08, E-09, E-17) | — |
| Sécurité du navigateur (CSP, XSS, redirection) | 05, 11 (E-16) | Exécution réelle dans un navigateur |
| API et services Web | 04, 05, 12 | — |
| Fichiers | 11 (archive : noms d'entrées, formules, E-11) | Aucun téléversement de fichier dans l'API |
| Authentification, session | 01, 08 | Mots de passe, MFA : Keycloak |
| Autorisation | 02, 03, 09, 10 | — |
| Jetons autonomes | 01, 08 | Clés publiques OIDC réelles |
| OAuth, OIDC | 08 (`iss`, `aud`) | PKCE, état, déconnexion : Keycloak arrêté |
| Cryptographie, communication sécurisée | 08 | TLS, HSTS, stockage des clés : hébergement |
| Configuration | 05, 12 | Durcissement de l'hôte |
| Protection des données | 03, 05 (`no-store`), 11 | Purge et archives : données d'essai absentes du tenant voisin |
| Journalisation et erreurs | 04, 05, 08, 12 | Contenu du journal |

Le WSTG v4.2 est la version stable (5.0 en développement) : ses thèmes configuration, identité, autorisation, session, validation
des entrées, erreurs, cryptographie, logique, client et API sont couverts par les mêmes familles, avec les mêmes limites.

## 4. Veille des versions réellement utilisées

Toutes les pages ont été consultées le **24 novembre 2026**. Seul ce qui y a été lu est affirmé ; l'exploitabilité n'a pas été
démontrée (ni exploitation, ni Trivy ce jour).

| Composant (constaté dans la pile ou le dépôt) | Ce que dit la source | Effet ici et action |
|---|---|---|
| nginx **1.29.8** (image `nginx-unprivileged:1.29-alpine`) | [Avis nginx](https://nginx.org/en/security_advisories.html) : 27 avis de 2026 ont une plage contenant 1.29.8, corrigés dans 1.30.1 à 1.30.8 et la branche 1.31 ; trois classés *major* et communs : CVE-2026-123007 (HTTP/2), CVE-2026-118899 (TLS 1.3), CVE-2026-42533 (`map` + regex) ; *medium* : CVE-2026-123634 (`resolver`) | **Corrigé le 26 novembre 2026** : image `nginx-unprivileged:1.31-alpine` (nginx 1.31.7, branche principale : la dernière image stable publiée, 1.30.6, précède 1.30.7 et 1.30.8). |
| Tomcat **11.0.25** | [Tomcat 11](https://tomcat.apache.org/security-11.html) : 11.0.26 (15 sept.), 11.0.27 (12 oct.) et 11.0.29 (13 nov.) corrigent des failles dont plusieurs *Important* touchant 11.0.25 (p. ex. CVE-2026-86350, mélange d'en-têtes, 11.0.22 à 11.0.25 ; CVE-2026-101356 et CVE-2026-116830, HTTP/2) | **Corrigé le 26 novembre 2026** : Tomcat 11.0.29 (surcharge de `tomcat.version`, Spring Boot 4.1.3 n'embarquant que 11.0.27). |
| Spring Security **7.1.1** (Spring Boot 4.1.1) | CVE du 19 nov. ([liste](https://spring.io/security/)), 7.1.0–7.1.2 touchées, corrigées en 7.1.3 : [59330](https://spring.io/security/cve-2026-59330) WebAuthn, [59331](https://spring.io/security/cve-2026-59331) RSocket, [59333](https://spring.io/security/cve-2026-59333) `IpAddressMatcher`, [59273](https://spring.io/security/cve-2026-59273) `ELRequestMatcher` | **Corrigé le 26 novembre 2026** : Spring Boot 4.1.3, Spring Security 7.1.3. |
| react-router **8.4.0** | [Netlify, 18 nov.](https://netlify.com/changelog/2026-11-18-react-router-security-vulnerabilities) : GHSA-2rq8-3rm6-2w8f (rendu serveur) et GHSA-qhgm-jj2j-75wj (prototype) touchent 8.0.0–8.5.0, corrigées en 8.5.1 ; la redirection ouverte GHSA-7m2v-44vx-v55w est corrigée dès 8.3.1 | **Corrigé le 26 novembre 2026** : react-router 8.5.3. |
| Vite **8.3.2** (construction) | Résultat de recherche : [GHSA-9jrq-w75r-8gcw](https://osv.dev/GHSA-9jrq-w75r-8gcw), faible, 8.3.0 à 8.3.2, corrigée en 8.3.3 (résumé lu, page non ouverte) | **Corrigé le 26 novembre 2026** : Vite 8.3.8. |
| Keycloak **26.2.5** | [Keycloak Advisory Watch](https://buttondown.com/keycloak-advisory-watch/archive/keycloak-security-fixes-in-2682-8042/) : 26.8.2 (5 nov.) corrige 33 CVE, dont une critique et quatre élevées ; 26.2 n'y est pas mentionnée | **Mis à jour le 26 novembre 2026** : image 26.8.2 (pile de démonstration seulement) ; import du royaume **non rejoué** (port 8105 occupé par un autre projet) : à vérifier au prochain démarrage de Keycloak. |
| PostgreSQL **17.12** | [PostgreSQL 17](https://www.postgresql.org/support/security/17/) : correctifs les plus récents dans 17.12 | À jour. `postgres:17` n'est pas épinglée : fixer 17.12 |
| PDFBox **3.0.8** | [CVE-2026-23907](https://nvd.nist.gov/vuln/detail/CVE-2026-23907) et CVE-2026-33929 (résumé de recherche) : exemples d'extraction, 3.0.0 à 3.0.7 | Hors plage, code d'exemple non embarqué |
| POI **5.4.1**, Jackson 3.1.7 / 2.21.7, Nimbus 10.9.1, pilote PostgreSQL 42.7.13, Hibernate 7.4.5 | [Page POI](https://poi.apache.org/security.html) : aucun avis listé ; les autres n'ont pas été cherchés | Non conclu : Trivy de nuit |

Référentiels : [OWASP Top 10:2025](https://top10.owasp.org/2025) ·
[OWASP API Security Top 10:2023](https://api-security.owasp.org/editions/2023/en/0x11-t10) (aucune édition plus récente mentionnée) ·
[ASVS 5.0.0](https://asvs.owasp.org/) · [WSTG v4.2](https://owasp.org/www-project-web-security-testing-guide/).
