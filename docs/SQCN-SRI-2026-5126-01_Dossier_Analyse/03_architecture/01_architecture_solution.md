# Architecture de la solution VinaMedic — antibiogouvernance

> Documents liés : C1 à C4 [02](02_c4_c1_a_c4.md) · MCD [03](03_mcd_global.md) · séquences [04](04_diagrammes_sequence.md) ·
> BPMN 2.0 [05](05_bpmn_2_0.md) · déploiement [06](06_deploiement.md) · CI/CD et DevSecOps [07](07_cicd_devsecops.md) ·
> référentiels dynamiques [08](08_referentiels_dynamiques.md) · intégrations HL7 [09](09_integrations_hl7.md) · sécurité [10](10_securite.md).

## 1. Principes

| Principe | Application |
|---|---|
| **SaaS multi-organisme** | Une version sert plusieurs organismes (CISSS) ; isolation par organisme jusqu'à la base (Row-Level Security PostgreSQL) |
| **Aucune référence figée** | Antibiotiques, classes ATC, DDD, organismes, précautions, unités, priorités, types d'intervention, modèles de notes, règles et seuils sont des **données versionnées** de l'organisme — [08](08_referentiels_dynamiques.md) |
| **Monolithe modulaire** | Un déployable, des contextes métier isolés (DDD), dépendances vers l'intérieur (Clean Architecture), règles vérifiées par ArchUnit |
| **CQRS léger** | Commandes par cas d'utilisation ; lectures dédiées (projections SQL) pour la ligne du temps, les listes et les indicateurs |
| **Spring Data** | Persistance par Spring Data JPA (agrégats) et `JdbcClient` (projections et agrégats SQL) ; Liquibase crée le schéma |
| **Événements internes** | Un résultat ou une administration reçus publient un événement dans la même transaction ; le dépistage l'écoute |
| **Sécurité par défaut** | Refus par défaut, permissions codées et rôles configurables, journal d'audit chaîné, chiffrement des identifiants |

## 2. Pile technique

| Couche | Choix | Raison |
|---|---|---|
| Serveur | **Java 25, Spring Boot 4.1**, Maven | LTS, écosystème santé, même socle que les autres produits VINA |
| Persistance | **PostgreSQL 17**, Spring Data JPA, `JdbcClient`, Liquibase | RLS, JSONB pour les paramètres de règles, agrégats SQL pour DDD/DOT/LOT |
| Interface | **React 19**, TypeScript strict, Vite, TanStack Query, react-i18next | Même socle que PCI ; accessibilité WCAG 2.2 AA |
| Intégration | Récepteur HL7 v2 (MLLP et HTTP), analyseur interne, file d'entrée persistante | Idempotence MSH-10, rejeu, quarantaine |
| Documents | PDF/A (notes, rapports), Apache POI (XLSX), Code 128 (codes à barres) | DV-2.5, 2.13, 2.15 |
| Identité | Locale + **LDAPS/Active Directory** ; TOTP ; OIDC (Entra ID) en option | DV-4.3, 4.17 |
| Exploitation | Actuator, Prometheus, journaux JSON | DV-5.9 |
| Hébergement | Conteneurs ; région Canada (Montréal) | DV-4.21 |

## 3. Modules (contextes métier)

| Module | Origine | Responsabilité | Exigences |
|---|---|---|---|
| `commun` | Socle PCI | Identifiants, organisme courant, horloge et UUID injectés, erreurs RFC 9457, sécurité | — |
| `locataire` | Socle PCI | Registre des organismes, suspension, **espace superadmin** (plateforme) | — |
| `identite` | Socle PCI | Utilisateurs, rôles de l'organisme, permissions du code, LDAPS/AD, MFA, mots de passe | EF-30 à 33 |
| `referentiel` | Socle PCI | Catalogues versionnés, correspondances de codes source, terminologie locale | EF-02, EF-24 |
| `organisation` | Socle PCI | Installations, unités de soins, cliniques ambulatoires | EF-09 |
| `configuration` | Socle PCI | Paramètres de l'organisme, tableaux de bord, formulaires | EF-02 |
| `audit` | Socle PCI | Journal de consultation et de configuration, chaîne d'empreintes, export de preuve | EF-34 |
| `retention`, `portabilite` | Socle PCI | Conservation, purge, export complet et destruction | EC-02, EC-08 |
| `notification`, `incident` | Socle PCI | Courriels, avis ; registre des incidents de sécurité | ENF-11 |
| `integration` | Socle PCI, étendu | Connecteurs HL7 (ADT, RDE/RAS, ORU), file, quarantaine, rejeu | EF-21, 22 |
| `patient` | Socle PCI | Usager, identifiants chiffrés (NAM, dossier), démasquage audité | EF-16 |
| `parcours` | Socle PCI | Séjours, mouvements, jours-présence (dénominateurs) | EF-17, EF-08 |
| `laboratoire` | Socle PCI | Résultats (préliminaire, final, corrigé) : hématologie, biochimie, dosages | EF-12 |
| **`pharmacie`** | Nouveau | Ordonnances et **administrations** d'antimicrobiens (GespharX) : molécule, dose, voie, fréquence, jour | EF-25, 26 |
| **`microbiologie`** | Nouveau | Cultures, isolats, antibiogrammes (S/I/R), **antibiogrammes cumulés** (CLSI M39) | EF-18, 27 |
| **`consommation`** | Nouveau | DDD, DOT, LOT, fenêtres avant/pendant l'infection | EF-08, 25, 26 |
| **`decision`** | Nouveau | Règles d'aide à la décision versionnées, dépistage, **alertes** (priorité, nouveauté, suppression, report), avertissements | EF-10, 11, 19, 23, 28, 29 |
| **`suivi`** | Nouveau | Listes de travail, suivis d'usager et leur transfert, **ligne du temps**, verrou optimiste | EF-03, 09, 12, 17 |
| **`intervention`** | Nouveau | Interventions, résultats, **notes évolutives**, modèles, **signature électronique**, PDF, dépôt | EF-13 à 16 |
| **`rapport`** | Nouveau | Modèles préconfigurés et ad hoc, graphiques, corrélations, exports PDF/XLSX/CSV | EF-04 à 07, 27 |

Règles de dépendance (ArchUnit) : un module n'accède jamais aux entités ni aux tables d'un autre ; il passe par un **port publié**
(interface du module fournisseur, DTO en sortie) ou par un **événement**. Exemple : `consommation` lit les jours-présence par le
port `PresenceSejours` de `parcours` et les administrations par le port `AdministrationsAntimicrobiens` de `pharmacie`.

## 4. Couches d'un module

```
ca.vinaitsolution.vinamedic.<module>
├── domaine/          entités, objets-valeurs, règles, ports (interfaces) — aucune dépendance technique
├── application/      un cas d'utilisation = une classe ; commandes, requêtes, événements
├── infrastructure/   adaptateurs : Spring Data JPA, JdbcClient, HL7, PDF, courriel
└── api/              contrôleurs REST : traduire HTTP ↔ commande, rien d'autre
```

## 5. Flux principaux

1. **Réception** (P1) : message HL7 → `integration` (idempotence, analyse, correspondance des codes par `referentiel`) →
   port du module cible (`parcours`, `pharmacie`, `laboratoire`, `microbiologie`) → événement publié.
2. **Dépistage** (P2) : `decision` écoute `AdministrationEnregistree`, `ResultatRecu`, `MouvementEnregistre`, évalue les règles en
   vigueur de l'organisme et crée ou met à jour une **alerte** (dédoublonnée) ; un passage quotidien réévalue les durées.
3. **Intervention** (P3-P4) : la liste de travail (`suivi`) présente les alertes par portée ; l'intervention (`intervention`)
   ferme ou reporte l'alerte ; la note évolutive est générée d'un modèle, signée, rendue en PDF et déposée.
4. **Indicateurs** (P5) : `consommation` et `microbiologie` calculent ; `rapport` compose, exporte et planifie.

Détail par diagrammes : [04_diagrammes_sequence.md](04_diagrammes_sequence.md), [05_bpmn_2_0.md](05_bpmn_2_0.md).

## 6. Décisions ouvertes

| # | Décision | Dépend de |
|---|---|---|
| D-01 | Dépôt des notes au dossier : HL7 MDM^T02, dépôt de fichier, ou DSQ | Q-06 |
| D-02 | Signature : clé de l'établissement (PKI) ou signature applicative avec horodatage | Q-08 |
| D-03 | Hébergement : nuage qualifié MCN ou centre de données de l'établissement | Q-07 |
| D-04 | Moteur d'interface de l'établissement (Rhapsody, Cloverleaf…) en amont, ou connexion directe | Q-04 |
