# Périmètre, acteurs et processus

## 1. Périmètre

| Dans le périmètre | Hors périmètre |
|---|---|
| Réception en temps réel des données ADT, pharmacie, laboratoire et urgences (HL7) | La prescription et la validation pharmaceutique (GespharX) |
| Dépistage, alertes, listes de travail, interventions, notes évolutives signées | Le dossier clinique informatisé de l'établissement |
| Indicateurs DDD/DOT/LOT, antibiogrammes cumulés, corrélations, rapports et exports | La surveillance SI-SPIN des infections nosocomiales |
| Configuration de la terminologie, des règles et des référentiels par l'établissement | L'administration du réseau et des postes de l'établissement |
| Espace superadmin de la plateforme (organismes, modules, plans) | |

**Organisme (tenant)** : Santé Québec — CISSS de la Côte-Nord. **Installations** : hôpitaux de Baie-Comeau et de Sept-Îles
(urgences Med-Urge) et autres sites (Stat-Urgence) [SOURCE DV-2.21]. La liste exacte des installations, unités et lits est une
donnée de configuration, à obtenir (Q-03).

## 2. Acteurs

| Acteur | Rôle dans la solution | Profil (RBAC) |
|---|---|---|
| Pharmacien en infectiologie / antibiogouvernance | Revoit les alertes, intervient, rédige et signe les notes | `PHARMACIEN_ATB` |
| Microbiologiste-infectiologue | Consulte, valide les règles, intervient | `MEDECIN_INFECTIO` |
| Pharmacien d'unité (modèle décentralisé) | Traite la liste de travail de son unité | `PHARMACIEN_UNITE` |
| Conseillère en PCI | Consulte les corrélations et les profils de résistance | `CONSULTATION_PCI` |
| Superutilisateur (pilote) | Configure terminologie, règles, modèles de notes et rapports préconfigurés | `SUPERUTILISATEUR` |
| Administrateur de l'organisme | Comptes locaux, rôles, groupes AD, journaux | `ADMIN_ORGANISME` |
| Comité d'antibiogouvernance, direction | Rapports et tableaux de bord | `RAPPORTS` |
| Superadmin de la plateforme (VINA) | Crée les organismes, active les modules ; **n'accède pas** aux données de santé | `SUPERADMIN` |
| Systèmes sources | GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence (HL7) | Clients machine |

Les profils sont des **rôles de l'organisme** (données) composés de **permissions** (code) — voir
[08_referentiels_dynamiques.md](../03_architecture/08_referentiels_dynamiques.md) §4.

## 3. Processus

| # | Processus | Déclencheur | Résultat | BPMN |
|---|---|---|---|---|
| P1 | Intégration d'un message clinique | Message HL7 reçu | Donnée normalisée, ou message en quarantaine | [05_bpmn_2_0.md](../03_architecture/05_bpmn_2_0.md) §1 |
| P2 | Dépistage et alerte | Nouvelle donnée, ou passage quotidien | Alerte priorisée, ou rien | §2 |
| P3 | Revue d'alerte et intervention | Alerte dans une liste de travail | Intervention documentée (acceptée, refusée, reportée) | §3 |
| P4 | Note évolutive et signature | Intervention à consigner | Note signée, PDF déposé au dossier | §4 |
| P5 | Production des indicateurs et rapports | Demande, ou calendrier | Rapport, export PDF/Excel | §5 |
| P6 | Configuration de la terminologie et des règles | Superutilisateur | Nouvelle version de référentiel ou de règle, en vigueur à une date | §6 |
