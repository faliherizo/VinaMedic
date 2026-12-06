# 15 — Rapports

| | |
|---|---|
| Exigences | EF-05, EF-06, EF-07, EF-27, EF-04, EF-08 |
| Route | `/rapports` (critères portés par l'URL) |
| Page React | `frontend/src/rapport/ui/page/PageRapports.tsx` |
| Permission (code) | `rapport.executer` ; exports `rapport.exporter` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/15-rapports-1280.svg) · [téléphone, 390 px](../svg/15-rapports-390.svg) |
| Écarts | [E-13](../README.md#e-13), [E-17](../README.md#e-17) |

![Rapports, portable](../svg/15-rapports-1280.svg)

## But

Exécuter un rapport préconfiguré ou composer un rapport ad hoc en temps réel, le lire en graphique et en tableau, l'exporter.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-05 | Rapports préconfigurés par les superutilisateurs et rapports ad hoc, produits en temps réel | Un superutilisateur enregistre un modèle ; un utilisateur l'exécute ; un utilisateur compose un rapport ad hoc | un utilisateur exécute un modèle ; il compose un rapport ad hoc |
| EF-06 | Exports PDF et Excel (et CSV) de tout rapport | Le fichier s'ouvre dans Excel avec filtres ; PDF/A lisible | exports CSV, Excel (avec filtres) et PDF/A |
| EF-07 | Rapports graphiques ; triés par antibiotique ou classe, médecin, unité, période ; sur les alertes, suggestions, interventions et leur suivi ; sur les profils de résistance et les pathogènes ciblés | Chaque type de rapport existe au catalogue et se vérifie sur un jeu de données connu | graphiques ; tri par antibiotique ou classe, médecin, unité, période ; alertes, interventions, profils de résistance |
| EF-27 | Corrélations : résistance ↔ consommation ; consommation ↔ *C. difficile* ; résistance ↔ consommation par niveau (unité, installation) | Rapport de corrélation par niveau, sur données de référence | corrélations par niveau et synthèses (r de Pearson) |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | filtres à valeurs multiples portés par l'URL |
| EF-08 | Calcul et rapports DDD, DOT, LOT par période, unité, molécule, classe (ATC) ; types d'intervention et taux d'acceptation | Jeu de référence : valeurs attendues calculées à la main, égalité au centième | taux d'acceptation (proposé) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `rapport.executer` / `rapport.exporter` : Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil., Rapports.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Rapports préconfigurés : liste, « Exécuter le rapport ».
2. Rapport ad hoc : type, du, au, regroupement, filtres en cases avec recherche, « Produire le rapport ».
3. Résultat : nombre de lignes, graphique (« Mesure tracée ») doublé des valeurs écrites, tableau, synthèses et avertissement « Une corrélation n'est pas une causalité ».
4. Exports CSV, Excel, PDF.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune ligne pour ces critères. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « Choisissez un type de rapport. », « Saisissez deux dates valides… » |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : sections empilées, barres sous leur libellé, lignes en cartes. 1280 et 1680 px : graphique et tableau pleine largeur. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le graphique n'est jamais seul : valeurs écrites et tableau équivalent (1.1.1).
- Les listes de cases ont un champ « Rechercher : <filtre> » et annoncent « n sur N affichées ».
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Colonne « Taux d'acceptation » proposée pour le rapport des interventions (écart E-13).
