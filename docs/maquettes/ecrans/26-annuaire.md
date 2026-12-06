# 26 — Annuaire et second facteur

| | |
|---|---|
| Exigences | EF-30, EF-31, EF-33 |
| Route | `/administration/annuaire` |
| Page React | `frontend/src/identite/ui/page/PageAnnuaire.tsx` |
| Permission (code) | `identite.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/26-annuaire-1280.svg) |
| Écarts | aucun relevé |

![Annuaire et second facteur, portable](../svg/26-annuaire-1280.svg)

## But

Brancher l'annuaire Active Directory (LDAPS), donner les rôles par les groupes, déclarer le réseau interne.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-30 | Authentification LDAPS / Active Directory, ou locale | Les deux modes coexistent par organisme ; LDAP en clair refusé | LDAPS seulement, LDAP en clair refusé |
| EF-31 | Rôles (RBAC) ; révocation centralisée par rôle ou groupe AD | Retirer un groupe AD retire l'accès à la connexion suivante | retirer un groupe retire l'accès à la connexion suivante |
| EF-33 | MFA si exposé à Internet | TOTP ou fédération ; obligatoire hors du réseau de l'établissement | second facteur exigé hors des plages déclarées |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Admin org.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Paramètres de l'annuaire (état, adresse, bases, compte de service, certificat ; secret au coffre).
2. Groupes de l'annuaire et rôles.
3. Plages du réseau interne.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune correspondance : aucune personne de l'annuaire ne peut se connecter. » ; « Aucune plage déclarée : le second facteur est exigé partout. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Paramètres, correspondance, plage, retraits confirmés. |

## Comportement responsive

390 px : sections empilées. 1280 px : sections pleine largeur. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le retrait dit sa conséquence (« Les membres du groupe … perdront le rôle … »).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
