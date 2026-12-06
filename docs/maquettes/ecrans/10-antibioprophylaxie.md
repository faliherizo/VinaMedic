# 10 — Antibioprophylaxie chirurgicale

| | |
|---|---|
| Exigences | EF-28 |
| Route | `/antibiogouvernance/antibioprophylaxie` |
| Page React | `frontend/src/decision/ui/page/PageAntibioprophylaxie.tsx (section de la fiche : PageChirurgiesUsager.tsx)` |
| Permission (code) | `decision.prophylaxie.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/10-antibioprophylaxie-1280.svg) |
| Écarts | aucun relevé |

![Antibioprophylaxie chirurgicale, portable](../svg/10-antibioprophylaxie-1280.svg)

## But

Surveiller la qualité de l'antibioprophylaxie : choix, moment avant l'incision, durée après la chirurgie.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-28 | Surveillance qualitative de l'antibioprophylaxie chirurgicale | Choix, moment (avant incision), durée (≤ 24 h) jugés par règles configurables | choix, moment (avant incision), durée (≤ 24 h) jugés par règles configurables ; taux de conformité |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Pharm. ATB, Méd. infectio, Superutil. ; Cons. PCI en lecture.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Période d'incision (du, au), « Afficher la période ».
2. Conformité par règle : jugées, conformes, non conformes, sans objet, taux.
3. Cas chirurgicaux de la période : type, incision, fin, état, saisie par, lien vers le dossier.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune règle d'antibioprophylaxie n'a jugé de chirurgie dans la période. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Saisie et annulation (motif) d'une chirurgie, depuis la fiche de l'usager. |

## Comportement responsive

390 px : tableaux en cartes. 1280 px : deux tableaux pleine largeur. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Taux écrit avec ses comptes ; région d'état pour le nombre de chirurgies.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
