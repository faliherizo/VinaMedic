# 25 — Accès et rôles

| | |
|---|---|
| Exigences | EF-31, EF-30 |
| Route | `/administration/acces` |
| Page React | `frontend/src/identite/ui/page/PageAcces.tsx` |
| Permission (code) | `identite.lire` ; écriture `utilisateur.gerer` / `role.gerer` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/25-acces-1280.svg) |
| Écarts | [E-01](../README.md#e-01) |

![Accès et rôles, portable](../svg/25-acces-1280.svg)

## But

Composer les rôles de l'organisme à partir des permissions du code, inscrire les utilisateurs, attribuer et révoquer les accès.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-31 | Rôles (RBAC) ; révocation centralisée par rôle ou groupe AD | Retirer un groupe AD retire l'accès à la connexion suivante | rôles (RBAC), révocation centralisée |
| EF-30 | Authentification LDAPS / Active Directory, ou locale | Les deux modes coexistent par organisme ; LDAP en clair refusé | identités de connexion locales ou fédérées |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `utilisateur.gerer` / `role.gerer` : Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Rôles : code, nom, permissions ; « Nouveau rôle ».
2. Utilisateurs : utilisateur, état, « Accès », « Identités », « Réinitialiser le second facteur », « Désactiver ».
3. Fin de session : délai d'inactivité, durée absolue.

## États

| État | Présentation |
|---|---|
| Vide | « Aucun rôle n'est défini pour votre organisation. » ; « Aucun utilisateur n'est inscrit. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Rôle, utilisateur, attributions (rôle, portée), identités et invitation, réinitialisation du second facteur. |

## Comportement responsive

390 px : sections empilées, cartes. 1280 px : tableaux. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Chaque action nomme l'utilisateur.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
