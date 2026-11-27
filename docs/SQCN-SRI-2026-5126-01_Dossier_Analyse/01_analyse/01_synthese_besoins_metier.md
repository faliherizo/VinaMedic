# Synthèse des besoins métier — antibiogouvernance (SQCN-SRI-2026-5126-01)

## 1. Le métier en une page

L'**antibiogouvernance** (*antimicrobial stewardship*) est l'ensemble des actions qui visent l'usage optimal des antimicrobiens :
bon choix, bonne dose, bonne durée, bonne voie — pour guérir l'infection, limiter les effets indésirables, freiner la résistance
bactérienne et les infections à *Clostridioides difficile*. Au Québec, la circulaire ministérielle **2011-021** l'impose aux
établissements, et le guide de l'**A.P.E.S.** « Rôle du pharmacien d'établissement en infectiologie » (2021) en décrit la
pratique [SOURCE DV-2.18]. Agrément Canada en fait une pratique organisationnelle requise (POR).

Le travail quotidien d'une **équipe d'antibiogouvernance** (pharmacien en infectiologie, microbiologiste-infectiologue,
conseillère en prévention des infections) consiste à :

1. **Repérer** chaque jour les traitements qui méritent une intervention : antibiotique à large spectre prolongé, redondance,
   culture qui permet une désescalade, passage IV → PO possible, dose à ajuster à la fonction rénale, dosage sérique hors cible,
   durée dépassée, antibioprophylaxie chirurgicale trop longue [DÉDUCTION de DV-2.9, 2.22, 2.28].
2. **Intervenir** auprès du prescripteur : recommandation, acceptée ou refusée, puis suivie [DV-2.12].
3. **Documenter** au dossier de l'usager par une **note évolutive** signée [DV-2.13 à 2.15].
4. **Mesurer** la consommation (DDD, DOT, LOT), les résistances (antibiogrammes cumulés), les interventions et leur taux
   d'acceptation, et en rendre compte au comité, au MSSS et à Agrément Canada [DV-2.6, 2.7, 2.17, 2.26, 2.27].

Aujourd'hui, ce travail se fait par extraction manuelle de plusieurs systèmes (pharmacie GespharX, laboratoire Softmic,
admissions eClinibase, urgences Med-Urge et Stat-Urgence) et par tableurs. La solution doit **réunir ces données en temps réel**,
**dépister** les opportunités selon des règles paramétrables, **outiller** l'intervention et sa documentation, et **produire**
les indicateurs [DV-2.19 à 2.21].

## 2. Besoins par thème

| Thème | Besoin | Critères |
|---|---|---|
| **Données de l'usager réunies** | Ligne du temps (Gantt) : antibiotiques (début, fin), cultures préliminaires et finales, FSC, CRP, créatinine, dosages | DV-2.11, 2.24, 2.25 |
| **Dépistage** | Règles d'aide à la décision paramétrables ; antibiotiques sous surveillance choisis par l'établissement ; avertissement si une prescription sort des paramètres | DV-2.9, 2.22, 2.23, 2.28 |
| **Alertes** | Liste priorisée, nouvelles alertes du jour visibles, alertes impertinentes limitées, report à une date choisie | DV-2.10 |
| **Listes de travail** | Décentralisées : par unité ou clinique, par spécialité, par usager ; éditables ; suivi transférable entre utilisateurs | DV-2.8, 2.16 |
| **Interventions** | Documentées, typées, acceptées ou refusées, suivies, tracées | DV-2.12 |
| **Notes évolutives** | Modèles préétablis éditables ; impression ou PDF ; dépôt au dossier ; identifiants et codes à barres normalisés ; signature électronique | DV-2.13, 2.14, 2.15 |
| **Parcours de l'usager** | Localiser l'usager en alerte, suivre lieu, durée, service, médecin traitant ; trier par sexe, âge, spécialité, motif, durée | DV-2.16 |
| **Consommation** | DDD, DOT, LOT par période, unité, molécule ou classe (ATC) ; consommation au jour près par patient, voie, fréquence, quantité | DV-2.7, 2.24 |
| **Résistance** | Antibiogrammes cumulés modulables et exportables ; profils de résistance ; corrélations résistance ↔ consommation ↔ *C. difficile* | DV-2.17, 2.26 |
| **Antibioprophylaxie** | Surveillance qualitative en chirurgie | DV-2.27 |
| **Rapports** | Préconfigurés par les superutilisateurs et ad hoc ; graphiques ; tris multiples ; exports PDF, Excel | DV-2.3 à 2.6, 2.16 |
| **Terminologie locale** | Noms de précautions, abréviations des pathogènes et des antibiotiques, noms des surveillances et secteurs **configurables** | DV-2.1 |
| **Collaboration** | Consultation simultanée d'un dossier pendant qu'un autre l'édite | DV-2.2 |
| **Évolution réglementaire** | S'adapter aux changements de circulaire, de cadre MSSS, de POR | DV-2.18 |

## 3. Indicateurs que la solution calcule

| Indicateur | Définition | Dénominateur usuel |
|---|---|---|
| **DDD** (*Defined Daily Dose*) | Quantité administrée ÷ DDD de l'OMS pour la molécule et la voie (référentiel ATC/DDD) | 1 000 jours-présence |
| **DOT** (*Days of Therapy*) | Nombre de jours où **chaque** antimicrobien a été administré (2 molécules un même jour = 2 DOT) | 1 000 jours-présence |
| **LOT** (*Length of Therapy*) | Nombre de jours où **au moins un** antimicrobien a été administré | 1 000 jours-présence |
| Taux d'acceptation | Interventions acceptées ÷ interventions proposées | — |
| Antibiogramme cumulé | % d'isolats sensibles par organisme × antibiotique, **premier isolat par patient et par période** (méthode CLSI M39) | Isolats |

Les jours-présence viennent de l'ADT (eClinibase) ; les administrations, de la pharmacie (GespharX) ; les isolats et
sensibilités, du laboratoire (Softmic). Les **DDD de référence, codes ATC, classes et seuils sont des données configurables**,
jamais du code — voir [08_referentiels_dynamiques.md](../03_architecture/08_referentiels_dynamiques.md).

## 4. Ce qui n'est pas demandé

- La **prescription** elle-même (elle reste dans GespharX) : la solution conseille et avertit, elle ne prescrit pas.
- La surveillance des infections nosocomiales au sens PCI (SI-SPIN) : seulement les corrélations avec la consommation (DV-2.26).
- Une application mobile native : la compatibilité iOS/Android de l'environnement est demandée (DV-4.20), pas une application.
