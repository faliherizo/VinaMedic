# 09 — Alertes

| | |
|---|---|
| Exigences | EF-10, EF-11, EF-29, EF-24, EF-04, EF-17 |
| Route | `/antibiogouvernance/alertes` |
| Page React | `frontend/src/decision/ui/page/PageAlertes.tsx` |
| Permission (code) | `decision.alertes.lire` ; actions `decision.alertes.traiter`, intervenir `intervention.creer` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/09-alertes-1280.svg) · [téléphone, 390 px](../svg/09-alertes-390.svg) · [portable, modale ouverte](../svg/09-alertes-1280-modale.svg) |
| Écarts | [E-04](../README.md#e-04), [E-09](../README.md#e-09), [E-12](../README.md#e-12) |

![Alertes, portable](../svg/09-alertes-1280.svg)

## But

Revoir les opportunités d'intervention dépistées, par priorité, et décider : intervenir, marquer vue, reporter, déclarer impertinente.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-10 | Aide à la décision : identifier les situations qui demandent une intervention et suggérer une optimisation | Chaque règle du catalogue produit une alerte avec sa suggestion sur un cas déclencheur, aucune sur un cas témoin | chaque alerte porte sa règle, son motif et sa suggestion |
| EF-11 | Système d'alertes : liste, nouvelles du jour signalées, priorité (échelle), alertes impertinentes limitées, report à une date choisie | Priorité configurable ; « nouvelle » visible et annoncée (WCAG) ; suppression des doublons et délai de réarmement ; report remet l'alerte à la date | liste, nouvelles du jour signalées et annoncées, priorité (échelle), impertinence avec réarmement, report à une date |
| EF-29 | Avertissement lorsqu'une prescription ne respecte pas les paramètres définis | Une prescription hors paramètres produit un avertissement nommant le paramètre | avertissement de prescription nommant le paramètre hors limites |
| EF-24 | Sélection des antibiotiques sous surveillance | Liste configurable ; une molécule retirée cesse d'alerter | les molécules sous surveillance produisent leurs alertes |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | filtres combinés, portés par l'URL (livrés, VM-26) |
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | localiser l'usager en alerte : usager et lieu de chaque alerte (livré, VM-27) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `alerte.lire` / `alerte.traiter` : Pharm. ATB, Méd. infectio, Superutil. ; Pharm. unité pour **son unité** ; Cons. PCI en lecture.
- `alerte.reporter` : Pharm. ATB, Méd. infectio, Pharm. unité, Superutil.
- « Intervenir » : `intervention.creer` (Pharm. ATB, Méd. infectio, Pharm. unité).

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Filtres : état, priorité, « Nouvelles du jour seulement » (livrés) ; unité, règle (proposés), à valeurs multiples.
2. Région d'état : « n nouvelles alertes aujourd'hui sur cette page. »
3. Tableau : priorité (rang et libellé), usager et lieu (livré, VM-27 : identifiant court, puis « Unité (CODE) », « Unité non précisée (CODE) » ou « Lieu non disponible »), règle (et « Avertissement de prescription »), motif, suggestion, état (« Nouvelle », « Reportée jusqu'au… »), actions.
4. Pagination côté serveur.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune alerte ne correspond aux filtres. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Marquer vue, reporter (date), déclarer impertinente (motif) ; un conflit d'édition affiche le rechargement proposé. |

## Comportement responsive

390 px : chaque alerte en carte, actions pleine largeur empilées. 768 px : tableau à défilement contenu. 1280 et 1680 px : tableau complet, actions empilées dans leur cellule. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Une seule région `role="status"`, jamais remplacée : chargement et nombre de nouvelles annoncés sans déplacer le focus (4.1.3).
- Priorité écrite (rang et libellé), jamais la seule couleur.
- Chaque action nomme la règle (« Reporter — Durée de traitement dépassée »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Filtres état, priorité, règle et unité à valeurs multiples, portés par l'URL (écart E-04 comblé par VM-26) ; le médecin, absent de cette maquette, n'est pas un filtre des alertes.
2. Colonne « Usager et lieu » livrée (écart E-09 comblé par VM-27) : lieu du séjour en cours, rendu seulement dans les installations de la portée de l'utilisateur ; ouverte depuis la fiche (`?patientId=`), la liste le dit et rend tous les usagers d'un geste. Portée « son unité » du pharmacien d'unité non appliquée aux alertes elles-mêmes (écart E-12).
