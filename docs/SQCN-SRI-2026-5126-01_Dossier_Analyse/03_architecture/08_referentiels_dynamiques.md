# Données de référence dynamiques — aucune liste figée

> **Règle.** Aucune valeur fonctionnelle variable n'est codée en dur dans le serveur, l'interface, les migrations ou les
> maquettes : ni liste déroulante, ni table de référence, ni seuil, ni libellé. Chaque liste est un **catalogue de
> l'organisme**, administrable par écran, **versionné** et **daté**. Le code ne contient que le moteur, les permissions, les
> invariants de sécurité et des **stratégies** sélectionnables (DV-2.1, 2.18, 2.22, 2.23 ; reprise de l'ADR 0005 de la
> plateforme PCI).

## 1. Ce qui est catalogue (données) et ce qui est code

| Donnée | Nature | Administrée par | Exemple |
|---|---|---|---|
| Antimicrobiens (molécule, code ATC, classe, abréviation locale) | Catalogue | Superutilisateur | PIP-TAZO, J01CR05 |
| DDD de référence par molécule et voie, **datée** (l'OMS révise) | Catalogue daté | Superutilisateur | 14 g IV dès le 2019-01-01 |
| Antibiotiques sous surveillance | Sélection datée | Superutilisateur | Carbapénèmes, vancomycine |
| Microorganismes et abréviations locales | Catalogue | Superutilisateur | SARM, ERV, BGNPC |
| Précautions additionnelles | Catalogue | Superutilisateur | Contact, gouttelettes |
| Surveillances, secteurs d'activité, unités, cliniques, spécialités | Catalogues et structure | Superutilisateur, administrateur | — |
| Analyses de laboratoire suivies (FSC, CRP, créatinine, dosages) et leurs unités | Catalogue + correspondances | Superutilisateur | LOINC ou code local Softmic |
| Priorités d'alerte (échelle, couleur **doublée d'un libellé**) | Catalogue ordonné | Superutilisateur | 1 Urgente … 4 Faible |
| Types et résultats d'intervention | Catalogues | Superutilisateur | Désescalade ; acceptée / refusée / sans réponse |
| Modèles de notes évolutives, types de document et leurs codes | Gabarits versionnés | Superutilisateur | DOC-ATB-01 |
| Règles d'aide à la décision : **paramètres** (molécules, durées, seuils, fenêtres) | Versions datées, approuvées | Superutilisateur, médecin | Durée > 7 j pour la classe J01DH |
| Modèles de rapports préconfigurés | Gabarits | Superutilisateur | Consommation mensuelle par unité |
| Correspondances des codes des systèmes sources (GespharX, Softmic, eClinibase…) | Correspondances datées | Superutilisateur, administrateur | Code médicament GespharX → antimicrobien |
| Rôles et leurs permissions | Données de l'organisme | Administrateur | — |
| **Types de critère** de règle (DUREE_DEPASSEE, DESESCALADE_POSSIBLE…) | **Code** (stratégies fermées) | Développement | — |
| **Formats d'export** (PDF, XLSX, CSV), algorithmes (CLSI M39, DOT, LOT) | **Code** | Développement | — |
| **Permissions** (`note.signer`, `usager.identifiant.demasquer`…) | **Code** | Développement | — |

## 2. Modèle générique

```mermaid
erDiagram
  CATALOGUE ||--o{ VALEUR_CATALOGUE : contient
  CATALOGUE ||--o{ CORRESPONDANCE : "codes source"
  VALEUR_CATALOGUE ||--o{ LIBELLE_VALEUR : "par langue"
  CATALOGUE {
    uuid id
    uuid organisme_id
    string code
    string nature
    bool systeme
  }
  VALEUR_CATALOGUE {
    uuid id
    string code
    jsonb attributs
    int ordre
    date effet_debut
    date effet_fin
    bool actif
    bigint version
  }
  CORRESPONDANCE {
    string systeme_source
    string code_source
    date effet_debut
    date effet_fin
  }
```

- **Datée** : une valeur porte une période d'effet ; un calcul sur une période passée emploie la valeur qui était en vigueur
  (une DDD révisée par l'OMS ne réécrit pas la consommation de l'an dernier).
- **Retrait, jamais suppression** : une valeur employée par des données ne se supprime pas, elle se retire à une date.
- **Attributs typés** (`jsonb` validé par le schéma de la nature du catalogue) : la DDD porte `voie`, `quantite`, `unite`.
- **Langues** : libellés `fr-CA` obligatoires, autres langues facultatives.
- **Journalisée** : toute modification passe par le journal de configuration chaîné (`audit`).

## 3. Ce que voit l'interface

Une liste déroulante, un filtre ou une case à cocher **lit le catalogue par l'API** (`GET /api/v1/referentiels/catalogues/{code}/valeurs?date=…`),
mis en cache côté client avec invalidation à la modification. Le frontend ne contient **aucun tableau de valeurs métier** ; un
essai statique le vérifie (recherche de littéraux de codes métier dans `frontend/src`).

## 4. Gabarit d'amorçage d'un organisme

À la création d'un organisme, un **gabarit** charge des valeurs de départ marquées « amorçage », toutes modifiables et
retirables : classes ATC et DDD de l'OMS, antimicrobiens courants, microorganismes usuels, priorités, types d'intervention,
modèles de notes, rôles de la [matrice des opérations](../02_exigences/06_matrice_operations_par_role.md). Les migrations
Liquibase ne contiennent **aucune** donnée de client.
