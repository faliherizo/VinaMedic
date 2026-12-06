# 16 — Rapports préconfigurés

| | |
|---|---|
| Exigences | EF-05 |
| Route | `/administration/modeles-rapport` |
| Page React | `frontend/src/rapport/ui/page/PageModelesRapport.tsx` |
| Permission (code) | `rapport.modeles.administrer` |
| Rôle de la maquette | Superutilisateur |
| Maquettes | [portable, 1280 px](../svg/16-rapports-preconfigures-1280.svg) |
| Écarts | aucun relevé |

![Rapports préconfigurés, portable](../svg/16-rapports-preconfigures-1280.svg)

## But

Le superutilisateur enregistre les rapports que l'équipe reproduit souvent.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-05 | Rapports préconfigurés par les superutilisateurs et rapports ad hoc, produits en temps réel | Un superutilisateur enregistre un modèle ; un utilisateur l'exécute ; un utilisateur compose un rapport ad hoc | un superutilisateur enregistre un modèle |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `rapport.modele.gerer` : Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouveau rapport préconfiguré ».
2. Tableau : code, libellé, type, période (glissante ou fixe), « Modifier ».

## États

| État | Présentation |
|---|---|
| Vide | Aucun rapport préconfiguré : la commande pour commencer. |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Création et modification : code, libellés français et anglais, type, critères, période glissante (1 à 366 jours) ou fixe. |

## Comportement responsive

390 px : modèles en cartes ; modale plein écran. 1280 px : tableau. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Aides de saisie sous chaque champ (« Majuscules, chiffres… »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
