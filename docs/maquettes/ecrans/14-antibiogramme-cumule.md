# 14 — Antibiogramme cumulé

| | |
|---|---|
| Exigences | EF-18, EF-06, EF-07 |
| Route | `/microbiologie/antibiogramme-cumule` |
| Page React | `frontend/src/microbiologie/ui/page/PageAntibiogrammeCumule.tsx` |
| Permission (code) | `microbiologie.cumul.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/14-antibiogramme-cumule-1280.svg) |
| Écarts | [E-14](../README.md#e-14) |

![Antibiogramme cumulé, portable](../svg/14-antibiogramme-cumule-1280.svg)

## But

Publier le pourcentage d'isolats sensibles par organisme et antibiotique sur une période, selon CLSI M39.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-18 | Antibiogrammes cumulés modulables et exportables par période | Premier isolat par patient et période (CLSI M39) ; seuil minimal d'isolats configurable ; export | premier isolat par usager et période ; seuil minimal configurable ; export |
| EF-06 | Exports PDF et Excel (et CSV) de tout rapport | Le fichier s'ouvre dans Excel avec filtres ; PDF/A lisible | exports CSV et Excel ; PDF proposé |
| EF-07 | Rapports graphiques ; triés par antibiotique ou classe, médecin, unité, période ; sur les alertes, suggestions, interventions et leur suivi ; sur les profils de résistance et les pathogènes ciblés | Chaque type de rapport existe au catalogue et se vérifie sur un jeu de données connu | profils de résistance et pathogènes ciblés |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Pharm. ATB, Méd. infectio, Cons. PCI, Superutil. (lecture) ; paramètres : Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Période (au plus 5 ans), « Préciser le périmètre » (installations, unités, spécimens, organismes, antibiotiques, classes ATC), « Calculer l'antibiogramme cumulé ».
2. Résumé : nombre de premiers isolats ; rappel du seuil et de la règle du premier isolat.
3. Tableau organismes × antibiotiques : « 91 % sensibles », « Moins de 30 isolats » au lieu d'un pourcentage.
4. Exports, « Paramètres » (seuil, spécimens de dépistage).

## États

| État | Présentation |
|---|---|
| Vide | « Aucun isolat dans ce périmètre : élargissez la période ou retirez des filtres. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « Le calcul est refusé : corrigez le périmètre. » avec le filtre en cause. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Paramètres de l'antibiogramme cumulé. |

## Comportement responsive

390 px : un organisme par carte. 768 px : tableau à défilement contenu. 1280 et 1680 px : tableau complet. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Chaque cellule dit « sensibles » ; une case masquée dit pourquoi.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Export PDF absent de l'écran livré (écart E-14).
