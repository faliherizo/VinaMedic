# VM-02b — Durcissement avant production de la connexion locale

| | |
|---|---|
| Exigences | EF-30, EF-32, DV-4.17 (suite de [VM-02](VM-02.md)) |
| Origine | Contre-revue de sécurité de VM-02 (points A1–A4, R2, R4–R6, R8 du premier passage) |
| Décision | [ADR 0039](../adr/0039-session-locale-signee-par-la-plateforme.md), complétée |
| Branche | `feature/VM-02b-durcissement-connexion` |

## 1. Points et réponses

| # | Constat | Réponse | Preuve |
|---|---|---|---|
| A1 | Limiteur : mémoire non bornée sous balayage actif, balayage complet à chaque requête au-delà du seuil, course perdant une demande | `LinkedHashMap` en ordre d'accès, éviction de la clé la moins récente en O(1) au-delà du plafond, sous un seul verrou ; chaque file bornée à `maximum` instants. Pas de Caffeine : aucune dépendance de plus (construction hors ligne, chaîne d'approvisionnement) pour une carte peu sollicitée | `LimiteDebitMemoireAdaptateurTest` (10 × plafond de clés actives → ≤ plafond ; 64 demandes concurrentes → exactement le quota), contrat `LimiteDebitContrat` (doublure et adaptateur) |
| A2 | Un établissement sort par une ou quelques adresses (NAT) | Tentative visant un compte comptée par couple (origine, identifiant) ; origine seule pour les routes sans identifiant ; quota par organisation relevé et paramétrable (3 000/min) ; WAF : limite propre relevée à 1 000 requêtes / 5 min (justification ci-dessous) et sorties NAT déclarées (`cidr_sorties_etablissement`) exemptées | `ConnexionLocaleTest` (un collègue passe quand une personne s'acharne), invariants `terraform test`, plan JMeter `vm02b-quart` |
| A3 | Pas de durée absolue de session | `auth_time` dans le jeton, reconduit au renouvellement ; refus au décodage au-delà de la durée absolue de la plateforme (8 h) ; échéance et renouvellement bornés par celle du tenant si elle est plus stricte (`parametres_session.duree_absolue_minutes`, 60–1440) | `SessionLocaleJetonTest`, `PeriodeSessionTest`, `ConnexionLocaleTest`, contrat de l'émetteur |
| A4 | Permis Argon2 et calcul pendant le `FOR UPDATE` | Vérification (connexion) et hachage (définition) faits AVANT l'unité de travail ; l'unité relit le compte verrouillé et ne consigne l'issue que s'il n'a pas changé entre-temps | `ConnexionLocaleTest` : aucun calcul sous verrou (doublure qui observe l'unité), aucun échec compté si le mot de passe a changé pendant la vérification |
| R2 | `X-Forwarded-For` | `xff_header_processing_mode = "append"` explicite | invariant `repartiteur_ajoute_x_forwarded_for` |
| R4 | Code d'organisation résolu dans l'unité | Résolu avant (portée plateforme hors transaction) | lecture du gestionnaire, essais existants |
| R5 | Contexte `demo` possible en production | Refus au démarrage (avant toute migration) si `spring.liquibase.contexts` est vide ou contient `demo` hors des profils `local`/`perf` | `GardeDonneesDemonstrationTest`, invariant `aucune_donnee_de_demonstration_en_production` |
| R6 | Émetteur figé dans le client | Le client reconnaît une session locale à la revendication `generation` (propre aux sessions locales), plus à l'émetteur, qui reste configurable côté serveur | `sessionLocale.test.ts` |
| R8 | `modifie_le` non tenu | `@UpdateTimestamp` sur `CompteLocalJpa` | `ConnexionLocaleAdaptateursTest` |

## 2. Données

Changeset `identite:006-duree-absolue-session` : `parametres_session.duree_absolue_minutes INTEGER NULL CHECK (60..1440)`. API
`POST/GET /api/v1/acces/session` : champ facultatif `dureeAbsolueMinutes`.

## 3. Quotas retenus (par instance ; le WAF borne l'ensemble)

| Portée | Défaut | Variable |
|---|---|---|
| (origine, identifiant) — sessions, demandes de lien | 10 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORIGINE_IDENTIFIANT` |
| origine — politique, définition du mot de passe | 300 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORIGINE` |
| organisation | 3 000 / min | `VINAMEDIC_CONNEXION_LOCALE_PAR_ORGANISATION` |
| WAF, par adresse, `/api/v1/connexion/locale/*` | 1 000 / 5 min, sorties NAT déclarées exemptées | `limite_connexion_locale`, `cidr_sorties_etablissement` |

Changement de quart derrière un NAT non déclaré : ~200 personnes en 15 min, ~3 requêtes chacune (politique, session, une erreur) :
~200 requêtes par fenêtre de 5 min, ~600 si tout le quart arrive en 5 min ; 1 000 garde une marge du simple au double, moitié de la
limite générale (2 000). Risque résiduel : la limite générale du WAF (2 000 / 5 min / adresse, toutes routes) s'applique toujours à
un NAT non déclaré — déclarer les sorties de l'établissement.

## 4. Hors périmètre (noté)

`frontend/docker/nginx/vinamedic.conf.template` : `limit_req_zone $binary_remote_addr` compte l'adresse du nœud ALB (pas de
`real_ip_header`) — dette inscrite à `docs/REPRISE-SESSION.md`.
