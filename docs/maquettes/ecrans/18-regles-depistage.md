# 18 — Règles de dépistage

| | |
|---|---|
| Exigences | EF-23, EF-10, EF-19, EF-29, EF-28 |
| Route | `/administration/regles-depistage` |
| Page React | `frontend/src/decision/ui/page/PageReglesDepistage.tsx` |
| Permission (code) | `decision.regles.administrer` (rédiger) ; `decision.regles.approuver` (décider) |
| Rôle de la maquette | Superutilisateur |
| Maquettes | [portable, 1280 px](../svg/18-regles-depistage-1280.svg) · [portable, modale ouverte](../svg/18-regles-depistage-1280-modale.svg) |
| Écarts | [E-16](../README.md#e-16), [E-17](../README.md#e-17) |

![Règles de dépistage, portable](../svg/18-regles-depistage-1280.svg)

## But

Configurer les règles de dépistage : stratégie, seuils, priorité, date d'effet, approbation à deux personnes.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-23 | Dépistage des opportunités d'intervention selon des paramètres faciles à configurer | Un superutilisateur modifie un seuil par l'écran ; la règle s'applique dès sa date d'effet | un superutilisateur modifie un seuil par l'écran ; la règle s'applique dès sa date d'effet |
| EF-10 | Aide à la décision : identifier les situations qui demandent une intervention et suggérer une optimisation | Chaque règle du catalogue produit une alerte avec sa suggestion sur un cas déclencheur, aucune sur un cas témoin | chaque règle produit son alerte et sa suggestion |
| EF-19 | Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 ; adaptation aux changements réglementaires | Indicateurs et règles exigés présents ; tout seuil ou définition est une donnée versionnée | tout seuil ou définition est une donnée versionnée |
| EF-29 | Avertissement lorsqu'une prescription ne respecte pas les paramètres définis | Une prescription hors paramètres produit un avertissement nommant le paramètre | paramètres de prescription (dose minimale, maximale) |
| EF-28 | Surveillance qualitative de l'antibioprophylaxie chirurgicale | Choix, moment (avant incision), durée (≤ 24 h) jugés par règles configurables | règles d'antibioprophylaxie |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `regle.gerer` : Méd. infectio, Superutil.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. « Nouvelle règle ».
2. Par règle : versions (numéro, stratégie, paramètres, priorité, effet du, statut, rédigée par, décidée par), actions « Approuver », « Refuser », « Nouvelle version ».

## États

| État | Présentation |
|---|---|
| Vide | « Aucune règle de dépistage. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Rédaction : stratégie, paramètres de la stratégie, priorité, date d'effet, suggestion (français, anglais), délai de réarmement, règle active ; décision : approbation, refus motivé. |

## Comportement responsive

390 px : versions en cartes ; modale plein écran. 1280 px : tableau ; modale de 720 px. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Les paramètres obligatoires portent « (obligatoire) » dans l'étiquette.
- L'auteur ne voit pas « Approuver » sur sa propre version (absente, pas grisée).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.
