# VM-02b — Durcissement avant production de la connexion locale

| | |
|---|---|
| Exigences | EF-30, EF-32, DV-4.17 (suite de [VM-02](VM-02.md)) |
| Origine | Contre-revue de sécurité de VM-02 (points A1–A4, R2, R4–R6, R8 du premier passage) ; revue de VM-02b (AC-1 à AC-6, R-1 à R-8) |
| Décision | [ADR 0044](../adr/0044-connexion-locale-nat-duree-absolue-garde-demarrage.md), qui complète l'[ADR 0039](../adr/0039-session-locale-signee-par-la-plateforme.md) |
| Branche | `feature/VM-02b-durcissement-connexion` |

## 1. Points et réponses

| # | Constat | Réponse | Preuve |
|---|---|---|---|
| A1 | Limiteur : mémoire non bornée sous balayage actif, balayage complet à chaque requête au-delà du seuil, course perdant une demande | `LinkedHashMap` en ordre d'accès, éviction de la clé la moins récente en O(1) au-delà du plafond, sous un seul verrou ; chaque file bornée à `maximum` instants. Pas de Caffeine : aucune dépendance de plus (construction hors ligne, chaîne d'approvisionnement) pour une carte peu sollicitée | `LimiteDebitMemoireAdaptateurTest` (10 × plafond de clés actives → ≤ plafond ; 64 demandes concurrentes → exactement le quota), contrat `LimiteDebitContrat` (doublure et adaptateur) |
| A2 | Un établissement sort par une ou quelques adresses (NAT) | Tentative visant un compte comptée par couple (origine, identifiant) **et** par origine (toutes routes, 300/min) ; quota par organisation relevé et paramétrable (3 000/min) ; WAF : règle 35 de la connexion locale relevée à 1 000 requêtes / 5 min, sorties déclarées (`cidr_sorties_etablissement`) exemptées de la règle 35 et soumises à leur propre limite générale (règle 38, 10 000 / 5 min) au lieu de la règle 40 (2 000 / 5 min, reste d'Internet) | `ConnexionLocaleTest` (un collègue passe quand une personne s'acharne ; pulvérisation bornée par origine), invariants `terraform test`, plan JMeter `vm02b-quart` |
| A3 | Pas de durée absolue de session | `auth_time` dans le jeton, reconduit au renouvellement ; refus au décodage au-delà de la durée absolue de la plateforme (8 h) ; échéance et renouvellement bornés par celle du tenant si elle est plus stricte (`parametres_session.duree_absolue_minutes`, 60–1440) | `SessionLocaleJetonTest`, `PeriodeSessionTest`, `ConnexionLocaleTest`, contrat de l'émetteur |
| A4 | Permis Argon2 et calcul pendant le `FOR UPDATE` | Vérification (connexion) et hachage (définition) faits AVANT l'unité de travail ; l'unité relit le compte verrouillé et ne consigne l'issue que s'il n'a pas changé entre-temps | `ConnexionLocaleTest` : aucun calcul sous verrou (doublure qui observe l'unité), aucun échec compté si le mot de passe a changé pendant la vérification |
| R2 | `X-Forwarded-For` | `xff_header_processing_mode = "append"` explicite | invariant `repartiteur_ajoute_x_forwarded_for` |
| R4 | Code d'organisation résolu dans l'unité | Résolu avant (portée plateforme hors transaction) | lecture du gestionnaire, essais existants |
| R5 | Contexte `demo` possible en production | Refus au démarrage (avant tout bean ordinaire, donc avant Liquibase) hors des profils `local`/`perf` si `spring.liquibase.contexts` n'est pas une liste de la liste blanche (`production`, `test`) : `demo`, vide (= tous) et toute expression refusés | `ConfigurationGardeDemarrageTest`, `GardeDemarrageIntegrationTest` (base vierge restée vide), invariant `aucune_donnee_de_demonstration_en_production` (profils `local`/`perf`, contextes `demo`/`perf`, mots entiers) |
| R6 | Émetteur figé dans le client | Le client reconnaît une session locale à la revendication `generation` (propre aux sessions locales), plus à l'émetteur, qui reste configurable côté serveur | `sessionLocale.test.ts` |
| R8 | `modifie_le` non tenu | `@UpdateTimestamp` sur `CompteLocalJpa` | `ConnexionLocaleAdaptateursTest` |

### Revue de VM-02b

| # | Constat | Réponse | Preuve |
|---|---|---|---|
| AC-1 | `POST /api/v1/acces/session` remplaçait tout le jeu : l'écran, qui n'envoyait que le délai, effaçait la durée absolue | Serveur : `dureeAbsolueMinutes` absent = conservé, `null` explicite = plateforme, nombre = fixé (corps lu comme un arbre) ; client : champ facultatif lié, libellé, aide, erreur par champ, toujours envoyé | `ParametresSessionTest`, `ParametresSessionControllerTest`, `SectionSession.test.tsx` (axe-core à 0), `AccesGatewayHttp.test.ts` |
| AC-2 | Origine non comptée dès qu'un identifiant est présent (pulvérisation sans borne) | Origine comptée sur toutes les routes, en plus du couple et de l'organisation ; code d'organisation validé avant tout comptage ou hachage (400 sans coût) | `ConnexionLocaleTest`, `ConnexionLocaleControllerTest` (aucune clé comptée pour un code mal formé) |
| AC-3 | Course A4 côté succès non éprouvée | Bon mot de passe, redéfinition pendant la vérification : `ConnexionRefusee`, aucune session émise | `ConnexionLocaleTest` |
| AC-4 | Sorties déclarées non validées | IPv4, adresse de réseau, /24 au plus, `0.0.0.0/0` refusé | `terraform test` : trois `expect_failures` |
| AC-5 | Sorties déclarées encore soumises à la limite générale de 2 000 | Règle 38 propre (`limite_sorties_etablissement`, 10 000 / 5 min, validée) ; règle 40 limitée au reste d'Internet | invariant `sorties_etablissement_sous_leur_propre_limite_generale` |
| AC-6 | Invariant de démonstration aveugle à `perf` | Mots entiers : profils `local`/`perf`, contextes `demo`/`perf` | invariant `aucune_donnee_de_demonstration_en_production` |
| R-1 | Garde en liste noire | Liste blanche ; garde déplacée dans `commun/infrastructure/config/ConfigurationGardeDemarrage` (seul nom admis par `ResidenceTest` dans `config`) | essais ci-dessus |
| R-2 | `Clock.systemUTC()` dans le décodeur | `Horloge` injectée, expiration (validateur d'horodatage de Spring Security) comprise | `SessionLocaleJetonTest` sur horloge fixe |
| R-6, R-8 | Espace manquante ; jeton envoyé aux routes anonymes du plan `vm02b-quart` | Corrigés dans le générateur ; plan sans en-tête `Authorization`, montée de 5 min | `perf/plans/vm02b-quart.jmx` régénéré |
| R-7 | Arbitrages ajoutés au texte accepté de l'ADR 0039 | ADR 0044 ; l'ADR 0039 reprend son texte accepté avec un renvoi | `docs/adr/` |

## 2. Données

Changeset `identite:006-duree-absolue-session` : `parametres_session.duree_absolue_minutes INTEGER NULL CHECK (60..1440)`. API
`POST/GET /api/v1/acces/session` : champ facultatif `dureeAbsolueMinutes`.

## 3. Quotas retenus (par instance ; le WAF borne l'ensemble)

| Portée | Défaut | Variable |
|---|---|---|
| (origine, identifiant) — sessions, demandes de lien | 10 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORIGINE_IDENTIFIANT` |
| origine — toutes les routes anonymes | 300 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORIGINE` |
| organisation | 3 000 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORGANISATION` |
| WAF règle 35, par adresse, `/api/v1/connexion/locale/*` | 1 000 / 5 min, sorties déclarées exemptées | `limite_connexion_locale`, `cidr_sorties_etablissement` |
| WAF règle 38, par sortie déclarée, toutes routes | 10 000 / 5 min | `limite_sorties_etablissement` |
| WAF règle 40, par adresse du reste d'Internet, toutes routes | 2 000 / 5 min | — |

Changement de quart derrière un NAT non déclaré : ~200 personnes en 15 min, ~3 requêtes chacune (politique, session, une erreur) :
~200 requêtes par fenêtre de 5 min, ~600 si tout le quart arrive en 5 min ; 1 000 garde une marge du simple au double, moitié de la
limite générale (2 000). Côté API, 300 / min par origine laisse ~150 connexions par minute à une sortie : un quart de 200 personnes
arrivant sur plus de 80 secondes passe. Risque résiduel : un NAT non déclaré reste soumis à la règle 40 (2 000 / 5 min / adresse,
toutes routes) — déclarer les sorties de l'établissement.

## 4. Hors périmètre (noté)

`frontend/docker/nginx/vinamedic.conf.template` : `limit_req_zone $binary_remote_addr` compte l'adresse du nœud ALB (pas de
`real_ip_header`) — dette inscrite à `docs/REPRISE-SESSION.md`.
