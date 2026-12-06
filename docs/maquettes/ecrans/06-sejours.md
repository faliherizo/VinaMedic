# 06 — Séjours

| | |
|---|---|
| Exigences | EF-17, EF-04 |
| Route | `/parcours/sejours` |
| Page React | `frontend/src/parcours/ui/page/PageSejours.tsx` |
| Permission (code) | `parcours.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/06-sejours-1280.svg) |
| Écarts | [E-07](../README.md#e-07), [E-08](../README.md#e-08), [E-14](../README.md#e-14) |

![Séjours, portable](../svg/06-sejours-1280.svg)

## But

Trier et filtrer les séjours d'une installation par caractéristiques de l'usager et du séjour, pour localiser et suivre les usagers.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | tri par âge, sexe, spécialité, motif, durée ; export vers Excel |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | critères combinés |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil. (lecture).

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Critères : installation (obligatoire), période d'admission, spécialité, médecin traitant, raison d'admission (proposé), sexe, âge, durée ; « Trier par ».
2. Nombre de séjours trouvés (région d'état).
3. Tableau : admission, durée (en cours), spécialité, médecin, âge, sexe, lien vers la fiche.
4. « Exporter vers Excel » (proposé).

## États

| État | Présentation |
|---|---|
| Vide | « Aucun séjour ne correspond à ces critères. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « Choisissez une installation. » |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : critères d'une colonne, séjours en cartes. 1280 px : critères en rangées de quatre. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Les critères ont une étiquette visible et une aide (« Code du système source ; laissez vide pour tout retenir. »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Critères proposés en listes de valeurs à choix multiples et raison d'admission (écarts E-07, E-08).
2. Export Excel absent de l'écran livré (écart E-14).
