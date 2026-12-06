# 08 — Listes de travail

| | |
|---|---|
| Exigences | EF-09, EF-17, EF-04, EF-11 |
| Route | `/listes-travail` |
| Page React | `frontend/src/suivi/ui/page/PageListesTravail.tsx` |
| Permission (code) | `suivi.listes-travail.gerer` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/08-listes-travail-1280.svg) · [téléphone, 390 px](../svg/08-listes-travail-390.svg) · [portable, modale ouverte](../svg/08-listes-travail-1280-modale.svg) |
| Écarts | [E-06](../README.md#e-06), [E-08](../README.md#e-08) |

![Listes de travail, portable](../svg/08-listes-travail-1280.svg)

## But

Le pharmacien d'unité traite la liste de son unité, de sa clinique ou de sa spécialité : il localise chaque usager, voit ses alertes, l'annote, le retire, prend ou transfère son suivi, exporte la liste.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-09 | Listes de travail éditables par unité ou clinique ambulatoire, spécialité médicale, usager | Le pharmacien d'unité voit sa liste ; il ajoute, retire, annote un usager | le pharmacien d'unité voit sa liste ; il ajoute (depuis la fiche), retire, annote un usager |
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | lieu, durée, service, médecin, motif, sexe, âge ; tri par en-têtes ; export Excel ; transfert du suivi journalisé |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | filtres combinés, portés par l'URL (livrés, VM-26) |
| EF-11 | Système d'alertes : liste, nouvelles du jour signalées, priorité (échelle), alertes impertinentes limitées, report à une date choisie | Priorité configurable ; « nouvelle » visible et annoncée (WCAG) ; suppression des doublons et délai de réarmement ; report remet l'alerte à la date | alertes ouvertes, priorité et nouvelles du jour écrites |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `liste_travail.gerer` : Pharm. ATB, Méd. infectio, Superutil. ; Pharm. unité pour **son unité**.
- `suivi.transferer` : Pharm. ATB, Méd. infectio, Pharm. unité, Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Listes de l'utilisateur : nom, portée (unité, spécialité, personnelle), « Ouvrir la liste », « Renommer la liste » ; « Créer une liste de travail ».
2. Filtres de la liste ouverte : « Usagers en alerte seulement » (livré) ; médecin, motif, spécialité (proposés).
3. Tableau des usagers : identifiant court (lien vers la fiche), lieu et durée, service et médecin, motif, sexe et âge, alertes, annotation, suivi, actions « Annoter » et « Retirer ».
4. « Exporter vers Excel ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucune liste de travail n'est encore définie dans votre portée. » ; « Aucun usager ne figure dans cette liste. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Annoter (texte facultatif, 500 caractères au plus), retirer (confirmation), créer, renommer une liste. |

## Comportement responsive

390 px : chaque usager en carte (identifiant en titre, puis « Libellé : valeur »), actions pleine largeur. 768 px : tableau dans sa région à défilement horizontal focalisable. 1280 et 1680 px : tableau complet. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- En-têtes triables : bouton qui dit ce qu'il fait (« trier en ordre croissant »), `aria-sort` sur l'en-tête trié.
- « Nouvelle » écrite en toutes lettres dans la colonne Alertes (1.4.1).
- Les boutons d'une ligne nomment l'usager (« Annoter l'usager 5e080000 »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Filtres médecin, motif, spécialité à valeurs multiples (valeurs portées par les usagers de la liste) et « Usagers en alerte seulement » ; liste ouverte, tri, filtres et page portés par l'URL (écart E-06 comblé par VM-26).
2. Tableau en neuf colonnes comme la maquette (VM-26) ; une colonne regroupée garde un bouton de tri par donnée (lieu et durée : durée ; sexe, âge : sexe et âge) ; colonne Motif vide tant que PV2-3 n'est pas lu (écart E-08).
