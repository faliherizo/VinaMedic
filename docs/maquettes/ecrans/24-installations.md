# 24 — Installations et unités

| | |
|---|---|
| Exigences | EF-27, EF-09, EF-02 |
| Route | `/administration/installations` |
| Page React | `frontend/src/organisation/ui/page/PageInstallations.tsx` |
| Permission (code) | `organisation.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/24-installations-1280.svg) |
| Écarts | aucun relevé |

![Installations et unités, portable](../svg/24-installations-1280.svg)

## But

Tenir la structure de l'organisme (installations, unités), niveaux des listes de travail, de la consommation et des corrélations.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-27 | Corrélations : résistance ↔ consommation ; consommation ↔ *C. difficile* ; résistance ↔ consommation par niveau (unité, installation) | Rapport de corrélation par niveau, sur données de référence | niveaux unité et installation des corrélations |
| EF-09 | Listes de travail éditables par unité ou clinique ambulatoire, spécialité médicale, usager | Le pharmacien d'unité voit sa liste ; il ajoute, retire, annote un usager | unités des listes de travail |
| EF-02 | La terminologie de l'établissement est configurable : précautions additionnelles, abréviations des pathogènes et des antibiotiques, noms des surveillances et des secteurs | Un superutilisateur renomme une abréviation ; tous les écrans et rapports l'affichent sans redéploiement | noms des secteurs renommables |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouvelle installation », « Paramètres ».
2. Tableau : installation, type, période d'activité, état, « Unités », « Fermer ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucune installation n'est configurée pour votre organisation. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Création, fermeture datée, unités. |

## Comportement responsive

390 px : cartes. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- « Fermer » ouvre toujours une confirmation.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
