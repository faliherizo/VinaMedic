# 11 — Interventions

| | |
|---|---|
| Exigences | EF-13, EF-08, EF-04, EF-17 |
| Route | `/antibiogouvernance/interventions` (filtre `?patientId=` depuis la fiche) |
| Page React | `frontend/src/intervention/ui/page/PageInterventions.tsx` |
| Permission (code) | `intervention.lire` ; écriture `intervention.creer` / `intervention.modifier` |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/11-interventions-1280.svg) · [téléphone, 390 px](../svg/11-interventions-390.svg) · [portable, modale ouverte](../svg/11-interventions-1280-modale.svg) |
| Écarts | [E-05](../README.md#e-05), [E-10](../README.md#e-10), [E-13](../README.md#e-13) |

![Interventions, portable](../svg/11-interventions-1280.svg)

## But

Consigner chaque intervention auprès du prescripteur, suivre la réponse, corriger avec motif, en garder l'historique immuable et mesurer l'acceptation.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-13 | Documenter chaque intervention et en garder la trace (notes évolutives) | Intervention typée, résultat (acceptée, refusée, sans réponse), suivi daté ; historique immuable | intervention typée, résultat (acceptée, refusée, sans réponse), suivi daté ; historique immuable |
| EF-08 | Calcul et rapports DDD, DOT, LOT par période, unité, molécule, classe (ATC) ; types d'intervention et taux d'acceptation | Jeu de référence : valeurs attendues calculées à la main, égalité au centième | types d'intervention et taux d'acceptation (proposé) |
| EF-04 | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | filtres combinés, portés par l'URL (livrés, VM-26) |
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | usager et lieu de chaque intervention (livré, VM-27) |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `intervention.creer` / `.modifier` : Pharm. ATB, Méd. infectio, Pharm. unité.
- Lecture : Pharm. ATB, Méd. infectio, Pharm. unité.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Filtres : type, résultat, « En attente de réponse seulement » (livrés) ; période, unité (proposés).
2. Indicateurs de la sélection : nombre, taux d'acceptation (proposés).
3. Tableau : date, usager et lieu (livré, VM-27 : lien « Fiche de l'usager … » puis lieu), type, recommandation, résultat, dernier suivi, consignée par, actions « Historique », « Ajouter un suivi », « Corriger », « Notes évolutives ».
4. Pagination.

## États

| État | Présentation |
|---|---|
| Vide | « Aucune intervention ne correspond aux filtres. » |
| Chargement | « Chargement… » dans la région `role="status"`, zone marquée `aria-busy` ; la mise en page ne saute pas. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Consignation (depuis une alerte : l'alerte passe à « traitée »), suivi, correction motivée, historique (entrées de la première à la dernière). |

## Comportement responsive

390 px : chaque intervention en carte, actions empilées. 1280 et 1680 px : tableau complet. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Résultat écrit en toutes lettres (« En attente de réponse »).
- Chaque action nomme son contexte (« Corriger — Désescalade du 2026-11-25 »).
- Historique en liste ordonnée.
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Filtres type, résultat et unité à valeurs multiples, période du/au, portés par l'URL (écart E-05 comblé par VM-26) ; le médecin, absent de cette maquette, n'est pas un filtre des interventions.
2. Taux d'acceptation absent de l'écran et du rapport (écart E-13).
3. Colonne « Usager et lieu » livrée (écart E-10 comblé par VM-27) : lien vers la fiche par l'identifiant court, lieu du séjour en cours dans la portée de l'utilisateur.
