# 21 — Dépôt des notes au dossier

| | |
|---|---|
| Exigences | EF-14, EF-21 |
| Route | `/administration/depots-notes` |
| Page React | `frontend/src/intervention/ui/page/PageDepotsNotes.tsx` |
| Permission (code) | `intervention.depot.administrer` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/21-depots-notes-1280.svg) |
| Écarts | aucun relevé |

![Dépôt des notes au dossier, portable](../svg/21-depots-notes-1280.svg)

## But

Choisir comment les notes signées rejoignent le dossier de l'usager et suivre chaque dépôt.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-14 | Notes évolutives préétablies, éditables, avec suggestions ; impression, PDF, dépôt au dossier de l'usager | Modèle configurable → note générée → modifiée → PDF ; dépôt selon Q-06 | dépôt au dossier de l'usager selon la stratégie (Q-06) |
| EF-21 | Interopérabilité HL7 avec les systèmes de l'établissement | Messages HL7 v2 reçus, acquittés (ACK), rejouables | HL7 MDM avec accusé, rejouable |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `intervention.depot.administrer` : Superutil., Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Stratégie de l'organisme ; moteur d'interface (hôte, port, TLS).
2. Filtre « Statut » ; tableau des dépôts : version, nature, stratégie, statut, tentatives, dernier motif, créé le, traité le, « Rejouer ».

## États

| État | Présentation |
|---|---|
| Vide | Aucun dépôt. |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : dépôts en cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Statut écrit (« En échec ») et motif nommé.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
