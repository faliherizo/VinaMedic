# 12 — Notes évolutives

| | |
|---|---|
| Exigences | EF-14, EF-15, EF-16 |
| Route | `/antibiogouvernance/interventions/:id/notes` |
| Page React | `frontend/src/intervention/ui/page/PageNotesIntervention.tsx` |
| Permission (code) | `note.rediger` / `note.signer` (codes du serveur : `intervention.note.*`) |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/12-notes-evolutives-1280.svg) · [téléphone, 390 px](../svg/12-notes-evolutives-390.svg) · [portable, modale ouverte](../svg/12-notes-evolutives-1280-modale.svg) |
| Écarts | aucun relevé |

![Notes évolutives, portable](../svg/12-notes-evolutives-1280.svg)

## But

Produire la note évolutive d'une intervention à partir d'un modèle, la reprendre, la signer, la télécharger en PDF/A et suivre son dépôt au dossier de l'usager.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-14 | Notes évolutives préétablies, éditables, avec suggestions ; impression, PDF, dépôt au dossier de l'usager | Modèle configurable → note générée → modifiée → PDF ; dépôt selon Q-06 | modèle configurable → note générée → modifiée → PDF ; dépôt au dossier |
| EF-15 | Signature électronique : identité, contenu, date-heure, version, intégrité, piste d'audit | Toute modification après signature invalide l'empreinte ; la vérification nomme le signataire et l'heure | signature : identité, contenu, date-heure, version, intégrité ; toute modification après signature invalide l'empreinte ; la vérification nomme le signataire et l'heure |
| EF-16 | Contenu minimal d'une note : no de dossier + code à barres, no d'admission + code à barres, NAM, nom et prénom (≥ 30 caractères), date de naissance, sexe, code de type de document + code à barres | Le PDF porte chaque champ ; les codes à barres (Code 128) se relisent par un lecteur | le PDF porte no de dossier, no d'admission, NAM, nom et prénom, date de naissance, sexe, type de document, avec codes à barres Code 128 |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `note.rediger` / `note.signer` : Pharm. ATB, Méd. infectio, Pharm. unité.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Retour aux interventions », « Générer une note ».
2. Notes de l'intervention : type de document, état (brouillon, signée), version, modifiée le, « Ouvrir ».
3. Note ouverte : vérification d'intégrité (Intègre / Altérée / Jamais signée), texte de la version, « Enregistrer une nouvelle version », signature par mot de passe, signatures, « Télécharger le PDF », dépôts au dossier.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune note pour cette intervention. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Mot de passe refusé : message sous le champ ; la saisie du texte est conservée. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Générer une note : choix du modèle. |

## Comportement responsive

390 px : une colonne, zone de texte pleine largeur. 1280 et 1680 px : texte limité à 80 caractères par ligne. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- L'état d'intégrité est un texte complet (« Intègre : signée par … le … »), doublé d'une pastille.
- Le PDF/A est balisé (titre, langue) ; les codes à barres ont leur valeur imprimée.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. La vérification nomme le signataire, l'heure et la version (EF-15).
2. PDF/A avec contenu minimal et codes à barres (EF-16).
