# 07 — Réadmissions

| | |
|---|---|
| Exigences | EF-17 |
| Route | `/parcours/readmissions` |
| Page React | `frontend/src/parcours/ui/page/PageReadmissions.tsx` |
| Permission (code) | `parcours.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/07-readmissions-1280.svg) |
| Écarts | [E-03](../README.md#e-03) |

![Réadmissions, portable](../svg/07-readmissions-1280.svg)

## But

Mesurer la part des séjours suivis d'une réadmission dans un délai, pour corréler parcours et antibiothérapie.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | suivre le parcours et corréler (réadmission dans toute installation de l'organisation) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil. (lecture).

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Critères : sortie du, sortie au, délai (1 à 365 jours, 30 par défaut).
2. Résultat : taux écrit, comptes (réadmissions, séjours sortis).
3. Détail : séjour index, sortie, installation de réadmission, réadmission, écart ; « Hors de votre portée ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucun séjour sorti dans la période : aucun taux à calculer. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : une colonne, détail en cartes. 1280 px : critères en rangée. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le taux est écrit en texte, pas seulement en indicateur visuel.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
