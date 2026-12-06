# 20 — Modèles de note

| | |
|---|---|
| Exigences | EF-14, EF-15, EF-16 |
| Route | `/administration/modeles-notes` |
| Page React | `frontend/src/intervention/ui/page/PageModelesNotes.tsx` |
| Permission (code) | `intervention.modele.administrer` |
| Rôle de la maquette | Superutilisateur |
| Maquettes | [portable, 1280 px](../svg/20-modeles-notes-1280.svg) |
| Écarts | aucun relevé |

![Modèles de note, portable](../svg/20-modeles-notes-1280.svg)

## But

Configurer les notes évolutives préétablies, le NAM imprimé et la stratégie de signature.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-14 | Notes évolutives préétablies, éditables, avec suggestions ; impression, PDF, dépôt au dossier de l'usager | Modèle configurable → note générée → modifiée → PDF ; dépôt selon Q-06 | notes préétablies, éditables, avec suggestions |
| EF-15 | Signature électronique : identité, contenu, date-heure, version, intégrité, piste d'audit | Toute modification après signature invalide l'empreinte ; la vérification nomme le signataire et l'heure | qui scelle les notes signées |
| EF-16 | Contenu minimal d'une note : no de dossier + code à barres, no d'admission + code à barres, NAM, nom et prénom (≥ 30 caractères), date de naissance, sexe, code de type de document + code à barres | Le PDF porte chaque champ ; les codes à barres (Code 128) se relisent par un lecteur | type d'identifiant imprimé comme NAM, type de document |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `modele_note.gerer` : Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouveau modèle » ; tableau : code, libellé, type de document, état, « Modifier ».
2. « Numéro d'assurance maladie imprimé ».
3. « Signature des notes » : plateforme, certificat de l'établissement, VinaSign.

## États

| État | Présentation |
|---|---|
| Vide | Aucun modèle ; « Aucun type de document n'est encore proposé… » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Création et modification d'un modèle (texte préétabli, variables admises). |

## Comportement responsive

390 px : une colonne. 1280 px : tableau puis sections. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Variables admises écrites dans l'aide du champ.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
