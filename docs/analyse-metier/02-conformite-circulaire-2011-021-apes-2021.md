# Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 (EF-19, DV-2.18)

Story [VM-23](../stories/VM-23.md). Ce document prouve, critère par critère, ce que la solution fait des exigences réglementaires
d'antibiogouvernance, et nomme ce qu'elle ne fait pas encore.

## 1. Portée retenue : ce que DV-2.18 exige

DV-2.18 ne demande pas de reproduire la circulaire ministérielle 2011-021 ni le guide de l'A.P.E.S. « Rôle du pharmacien
d'établissement en infectiologie – Recommandations » (2021). Il en limite l'application aux « **sections applicables selon les
exigences énumérées dans le présent document** » : les sections applicables sont donc celles que traduisent les critères de la
section 2 du Devis (DV-2.1 à DV-2.28). DV-2.18 exige en outre que la solution **s'adapte aux nouvelles exigences** (circulaire,
cadre de référence du MSSS, POR d'Agrément Canada) concernant le suivi qualitatif et quantitatif des antimicrobiens.

Le critère d'acceptation d'EF-19 en découle : « indicateurs et règles exigés présents ; tout seuil ou définition est une donnée
versionnée ». Ce document en fait la preuve en deux parties :

- §2 : chaque critère de la section 2 est rattaché à l'activité d'antibiogouvernance qu'il sert et à sa preuve exécutable ;
- §3 et §4 : chaque seuil ou définition est classé (donnée du tenant versionnée, donnée non versionnée, convention codée) et
  chaque écart est nommé avec la story qui le comble.

**Limite de la preuve** : les textes de la circulaire et du guide ne figurent pas au dossier de l'appel d'offres. La concordance
fine (chaque recommandation du guide prise une à une) relève d'une revue par un pharmacien en infectiologie du client, sur les
textes en vigueur ; elle n'est pas présumée ici.

## 2. Activités d'antibiogouvernance et preuves

Les quatre activités du programme sont celles de la [synthèse des besoins métier](../SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/01_synthese_besoins_metier.md) §1 :
**repérer**, **intervenir**, **documenter** et **mesurer**. S'y ajoutent les **assises** du programme (données, accès, configuration).
Les scénarios BDD sont dans [`backend/src/bdd/scenarios/`](../../backend/src/bdd/scenarios/).

| Critère | Exigence | Activité | Modules | Preuve exécutable |
|---|---|---|---|---|
| DV-2.1 | EF-02 terminologie de l'établissement | Assises | `referentiel`, `pharmacie` | BDD 08, 13 |
| DV-2.2 | EF-03 accès simultané à un dossier | Assises | tous | BDD 15, et la version lue dans 09, 10, 11, 12, 18, 21 |
| DV-2.3 | EF-04 filtres multiples | Mesurer | `rapport`, `consommation` | BDD 12, 19 |
| DV-2.4 | EF-05 rapports préconfigurés en temps réel | Mesurer | `rapport` | BDD 12 |
| DV-2.5 | EF-06 exportation des rapports | Mesurer | `rapport`, `microbiologie` | BDD 12, 18 ; écart E-14 → VM-30 |
| DV-2.6 | EF-07 rapports graphiques et tabulaires | Mesurer | `rapport`, `consommation` | BDD 12, 19 |
| DV-2.7 | EF-08 surveillance quantitative (DDD, DOT, LOT) | Mesurer | `consommation`, `pharmacie` | BDD 19 ; `CalculConsommationTest`, `JeuReferenceConsommationTest` |
| DV-2.8 | EF-09 listes de travail éditables (modèle décentralisé) | Repérer | `suivi` | BDD 09-listes-de-travail |
| DV-2.9 | EF-10 optimisation de l'antibiothérapie | Repérer | `decision` | BDD 11, 21 ; `PolitiquePassageIvPoTest`, `PolitiqueDesescaladeTest` |
| DV-2.10 | EF-11 alertes de nouvelle entrée | Repérer | `decision` | BDD 09-interventions, 21 |
| DV-2.11 | EF-12 intégration visuelle des données de l'usager | Repérer | `suivi` | BDD 20 |
| DV-2.12 | EF-13 documentation des interventions | Intervenir | `intervention` | BDD 09-interventions |
| DV-2.13 | EF-14 notes évolutives préétablies et éditables | Documenter | `intervention` | BDD 10 |
| DV-2.14 | EF-15 signature électronique | Documenter | `intervention` | BDD 10 |
| DV-2.15 | EF-16 contenu minimal des notes | Documenter | `intervention` | BDD 10 |
| DV-2.16 | EF-17 localiser les usagers en alerte | Repérer | `suivi`, `parcours` | BDD 04, 09-listes-de-travail |
| DV-2.17 | EF-18 antibiogrammes cumulés | Mesurer | `microbiologie` | BDD 17, 18 |
| DV-2.18 | EF-19 normes et règlements ; adaptation | Toutes | `decision`, `pharmacie`, `referentiel` | ce document ; BDD 13 (DDD datées), 21 (seuils versionnés), 11 (conformité jugée sur la version du jour de l'incision) |
| DV-2.19 | EF-20 programme complet en temps réel | Toutes | tous | BDD 24 (P6 → P5 sur un même usager) ; e2e `vm24-programme` |
| DV-2.20 | EF-21 interopérabilité | Assises | `integration` | BDD 04, 08, 16 |
| DV-2.21 | EF-22 interfaces GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence | Assises | `integration` | BDD 04, 16, 17, 22 |
| DV-2.22 | EF-23 dépistage selon des règles paramétrables | Repérer | `decision` | BDD 11, 21 |
| DV-2.23 | EF-24 antibiotiques sous surveillance | Repérer | `pharmacie`, `decision` | BDD 13, 21 |
| DV-2.24 | EF-25 consommation par patient, au jour | Mesurer | `consommation` | BDD 16 |
| DV-2.25 | EF-26 antibiotiques reçus avant une infection | Mesurer | `consommation` | BDD 19 |
| DV-2.26 | EF-27 corrélations résistance / consommation | Mesurer | `rapport` | BDD 12 |
| DV-2.27 | EF-28 antibioprophylaxie chirurgicale | Repérer, mesurer | `decision` | BDD 11 |
| DV-2.28 | EF-29 avertissements de prescription hors paramètres | Repérer | `decision` | BDD 21 |

## 3. Seuils et définitions : où ils vivent, comment ils changent

Une donnée est **versionnée** quand un changement crée une version datée sans effacer la précédente, et qu'un calcul sur une date
passée emploie la version alors en vigueur. Une colonne `version` de verrouillage optimiste n'est **pas** un versionnement : elle
n'empêche que les écritures concurrentes.

### 3.1 Données du tenant versionnées

| Seuil ou définition | Où | Versionnement | Preuve |
|---|---|---|---|
| DDD de référence par molécule et voie | `pharmacie` `DddReference` | date d'effet, ajout seul (déclencheur), pas d'antidate ; la consommation prend la DDD en vigueur le jour de l'administration | BDD 13 « DDD de référence datées », BDD 19 ; `ValorisationDddTest`, `HistoriquePharmacieAjoutSeulTest` |
| Molécules sous surveillance | `pharmacie` `PeriodeSurveillance` | périodes sans chevauchement, conservées après retrait | BDD 13 (EF-24), BDD 21 |
| Règles de dépistage et tous leurs paramètres : durée maximale, passage IV → PO, désescalade, fenêtre de surveillance, dose et voie hors paramètres, ajustement rénal (analyse, seuil), prophylaxie (durée, moment, choix), cibles | `decision` `RegleDepistage`, `VersionRegle` | versions numérotées à date d'effet, approuvées par une seconde personne, ajout seul ; l'alerte porte la version qui l'a levée | BDD 21 « un nouveau seuil approuvé s'applique dès sa date d'effet » ; BDD 11 ; `RegleDepistageTest`, `HistoriqueDecisionAjoutSeulTest` |
| Correspondances de codes des systèmes sources | `referentiel` `Correspondance` | date d'effet et de fin, remplacement à une date | BDD 08 |
| Valeurs des catalogues (types de chirurgie, échelle de priorités, analyses suivies…) | `referentiel` `ValeurCatalogue` | période de validité, suspension, retrait, jamais supprimées ; le libellé se corrige en place | `ValeursCatalogueTest`, `SuspensionValeurTest` |
| Paramètres de l'antibiogramme cumulé (seuil d'isolats, prélèvements de dépistage exclus) | `microbiologie` `ParametresCumul` | versions numérotées en ajout seul, version portée par l'export ; **sans date d'effet** (voir §4) | BDD 18 ; `ParametresCumulTest` |
| Formulaires et notes signées | `configuration`, `intervention` | versions publiées ; chaque note signée garde son instantané | BDD 10 |

### 3.2 Conventions codées, nommées et sourcées

Les définitions ci-dessous sont des **conventions de calcul reconnues**, codées comme stratégies (ADR 0005 : le code ne contient que
des stratégies). Elles ne sont pas des seuils de l'organisme. Un changement de convention passe par une stratégie ajoutée, pas par
la modification de l'existante.

| Convention | Où | Source |
|---|---|---|
| DOT (jour × usager × molécule), LOT (jour × usager) | `consommation` `Cumul` | définitions usuelles de la surveillance de l'usage des antimicrobiens ; source à citer dans le code (VM-36) |
| Dénominateur jours-présence (recensement de fin de journée : le jour d'admission compte, celui du départ non) ; taux pour 1 000 jours-présence | `consommation` `RecensementJours`, `Taux` | convention de recensement hospitalier ; source à citer (VM-36) |
| Dose attribuée à l'unité au moment de l'administration | `consommation` `AttributionDoses` | CDC/NHSN (cité dans le code) |
| Premier isolat par usager et micro-organisme, interprétation la moins sensible, résultats définitifs seulement, %S = S / (S + I + R), 30 isolats par défaut | `microbiologie` `ReglesCumul`, `SeuilIsolats` | CLSI M39 (cité dans le code) |
| Fenêtre de 24 h examinée avant l'incision | `decision` `DosesProphylaxie` | non citée dans le code ; source à citer (VM-36) |

Les **bornes** des paramètres de règle (par exemple 1 à 168 h pour la durée de prophylaxie, 1 à 90 jours pour la durée maximale)
sont des garde-fous de saisie, non des seuils réglementaires : elles encadrent toute valeur clinique plausible.

## 4. Écarts nommés et stories qui les comblent

| Écart | Conséquence | Story |
|---|---|---|
| Le **code ATC** d'une molécule se corrige en place | une révision annuelle de l'OMS reclasse aussi les périodes passées | VM-35 |
| Les **facteurs de conversion d'unités** n'ont pas de date d'effet | un facteur révisé ne peut pas être introduit sans réécrire le passé | VM-35 |
| Les **paramètres du cumul** n'ont pas de date d'effet | un cumul d'une période passée est recalculé avec les paramètres courants ; la version figure toutefois sur l'export | VM-36 |
| Les conventions du §3.2 ne sont pas **sélectionnables par le tenant** ; la tolérance de continuité des administrations est un paramètre de la plateforme | un organisme qui adopte une autre convention (dénominateur par admissions, recomptage du premier isolat sur 30 jours) attend une livraison | VM-36 |
| Aucune règle de **cible de dosage sérique** (vancomycine, aminosides) | la synthèse métier l'attend parmi les opportunités (déduction de DV-2.9, 2.22, 2.28) ; seule la règle d'ajustement rénal générique existe | VM-37 |
| Les modèles de rapport et les désignations de catalogues se modifient en place | sans effet sur un calcul passé (ils choisissent quoi afficher, pas comment calculer) | non retenu |

La **correction d'une DDD en vigueur** ([ADR 0057](../adr/0057-reprise-du-referentiel-journalisee-dans-la-transaction.md)) n'est pas un écart. Elle répare une saisie erronée, avec un
motif, l'avant et l'après conservés au journal des reprises. Un changement réglementaire de DDD passe par une nouvelle DDD datée,
qui ne touche pas le passé (BDD 13).

## 5. Adaptation à un changement réglementaire

| Changement | Geste dans la solution | Effet sur le passé |
|---|---|---|
| Nouvelle DDD de l'OMS | DDD ajoutée à sa date d'effet | aucun : la consommation passée garde la DDD alors en vigueur |
| Nouvelle durée recommandée, nouveau seuil, nouvelle molécule cible | nouvelle version de la règle, approuvée, à sa date d'effet | aucun : chaque alerte garde la version qui l'a levée ; la conformité d'une chirurgie est jugée sur la version du jour de l'incision |
| Molécule placée sous surveillance, ou retirée | période ouverte ou close | aucun : la période close est conservée |
| Nouveau code d'un système source | correspondance remplacée à une date | aucun |
| Nouvel indicateur exigé par le MSSS ou Agrément Canada | modèle de rapport sur les sources existantes ; sinon stratégie ajoutée (livraison) | aucun |
