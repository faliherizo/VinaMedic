# 04 — Recherche de patients

| | |
|---|---|
| Exigences | EF-17 |
| Route | `/patients` |
| Page React | `frontend/src/patient/ui/page/PageRecherchePatients.tsx` |
| Permission (code) | `patient.lire` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/04-recherche-usagers-1280.svg) |
| Écarts | [E-02](../README.md#e-02) |

![Recherche de patients, portable](../svg/04-recherche-usagers-1280.svg)

## But

Retrouver un usager par son nom et sa date de naissance, ou par la valeur exacte d'un identifiant, pour ouvrir sa fiche.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | localiser l'usager (point d'entrée vers sa fiche et son parcours) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `usager.lire` : Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil. (lecture, identité masquée).

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Recherche par nom (début, deux caractères au moins) et date de naissance.
2. Recherche par identifiant : type, valeur exacte (comparée par empreinte, jamais placée dans l'URL).
3. Résultats paginés : nom, prénom, date de naissance, état de l'identité.

## États

| État | Présentation |
|---|---|
| Vide | « Aucun patient ne correspond à ces critères. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | « Saisissez au moins deux caractères du nom. » sous le champ. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : formulaires d'une colonne, résultats en cartes. 1280 et 1680 px : deux formulaires en rangée. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le lien de chaque résultat nomme l'usager ; l'état de l'identité est écrit.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
