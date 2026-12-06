# 22 — Intégration des systèmes sources

| | |
|---|---|
| Exigences | EF-21, EF-22 |
| Route | `/administration/integration` |
| Page React | `frontend/src/integration/ui/page/PageIntegration.tsx` |
| Permission (code) | `integration.lire` |
| Rôle de la maquette | Administrateur de l'organisme |
| Maquettes | [portable, 1280 px](../svg/22-integration-1280.svg) |
| Écarts | [E-20](../README.md#e-20) |

![Intégration des systèmes sources, portable](../svg/22-integration-1280.svg)

## But

Surveiller les flux HL7 des cinq systèmes sources, configurer leurs connecteurs, rejouer un message en exception.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-21 | Interopérabilité HL7 avec les systèmes de l'établissement | Messages HL7 v2 reçus, acquittés (ACK), rejouables | messages HL7 v2 reçus, acquittés, rejouables |
| EF-22 | Interfaces GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence | Un connecteur par système, paramétré (pas codé) ; jeu de messages de chaque système accepté | un connecteur paramétré par système (GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- Admin org. (et exploitation) ; aucune donnée de santé affichée en clair.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Indicateurs des flux.
2. Connecteurs : connecteur, système source, types d'identifiant, état (proposé : preuve du jeu de messages), « Désactiver ».
3. Écouteurs MLLP.
4. Messages en exception : reçu le, connecteur, message, motif, « Rejouer » ou « À faire renvoyer par la source ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucun connecteur n'est configuré. » ; « Aucun message en exception. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Nouveau connecteur. |

## Comportement responsive

390 px : tableaux en cartes. 1280 px : tableaux. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Le motif d'exception est écrit.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. État « Jeu de messages à prouver » proposé pour eClinibase, Med-Urge, Stat-Urgence (écart E-20).
