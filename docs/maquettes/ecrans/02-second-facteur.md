# 02 — Second facteur du compte

| | |
|---|---|
| Exigences | EF-33 |
| Route | `/compte/second-facteur` |
| Page React | `frontend/src/identite/ui/page/PageSecondFacteur.tsx` |
| Permission (code) | session ouverte (compte local) |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/02-second-facteur-1280.svg) |
| Écarts | aucun relevé |

![Second facteur du compte, portable](../svg/02-second-facteur-1280.svg)

## But

Activer le second facteur TOTP de son compte depuis le réseau de l'établissement et conserver ses codes de secours.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-33 | MFA si exposé à Internet | TOTP ou fédération ; obligatoire hors du réseau de l'établissement | enrôlement TOTP : ressaisie du mot de passe, code QR et clé, confirmation par un code |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Tout utilisateur à compte local ; un compte fédéré voit le message « Votre session a été ouverte par le fournisseur d'identité de votre organisation… ».

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. État du second facteur (actif / non activé) et codes de secours restants.
2. Activation : mot de passe, « Activer le second facteur ».
3. Enrôlement : code QR (image à texte de remplacement) et clé saisissable, code de vérification, « Confirmer l'activation ».
4. Codes de secours affichés une seule fois, avec l'avertissement de les conserver.

## États

| État | Présentation |
|---|---|
| Vide | « Le second facteur n'est pas activé ». |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Aucune modale. |

## Comportement responsive

390 px : une colonne ; code QR à 240 px au plus. 1280 et 1680 px : contenu limité à 760 px. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- La clé est un texte sélectionnable, alternative au code QR (1.1.1).
- Ordre de tabulation : mot de passe → activer → code → confirmer.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
