# 05 — Fiche de l'usager — ligne du temps

| | |
|---|---|
| Exigences | EF-12, EF-25, EF-26, EF-17, EF-09, EF-03, EF-28, EF-13 |
| Route | `/patients/:id` |
| Page React | `frontend/src/patient/ui/page/PageFichePatient.tsx, sections composées dans frontend/src/app/routes/routes.tsx (`ComplementsFichePatient`)` |
| Permission (code) | `patient.lire` ; chaque section par sa permission (`pharmacie.administration.lire`, `suivi.ligne-temps.lire`, `microbiologie.lire`, `consommation.usager.lire`…) |
| Rôle de la maquette | Pharmacien en antibiogouvernance |
| Maquettes | [portable, 1280 px](../svg/05-fiche-usager-1280.svg) · [téléphone, 390 px](../svg/05-fiche-usager-390.svg) · [portable, modale ouverte](../svg/05-fiche-usager-1280-modale.svg) |
| Écarts | [E-02](../README.md#e-02), [E-08](../README.md#e-08), [E-11](../README.md#e-11) |

![Fiche de l'usager — ligne du temps, portable](../svg/05-fiche-usager-1280.svg)

## But

Tout ce qu'il faut pour revoir un usager en alerte : identité, parcours, alertes, antibiotiques reçus au jour près, ligne du temps, cultures et antibiogrammes, antibiotiques avant et pendant l'infection, chirurgies, interventions.

## Exigences servies

| EF | Exigence | Critère d'acceptation du dossier | Ce que l'écran en sert |
|---|---|---|---|
| EF-12 | Ligne du temps de l'usager : antibiotiques (début, fin), cultures préliminaires et finales, FSC, CRP, créatinine, dosages | Les quatre familles de données apparaissent sur un même axe, au jour près | séjour, antibiotiques (début, fin), cultures (préliminaire, final), FSC, CRP, créatinine, dosages sur un même axe au jour près, avec le tableau jour par jour équivalent |
| EF-25 | Consommation par patient au jour près : molécule, quantité administrée, fréquence, voie | Une administration HL7 se retrouve au jour près dans la ligne du temps et les calculs | antibiotiques administrés : molécule, quantité, fréquence, voie, au jour près |
| EF-26 | Antibiotiques pris avant une infection et pendant son traitement | Fenêtre « avant l'infection » paramétrable autour de la date de l'épisode | fenêtres « avant l'infection » et « pendant le traitement » paramétrées autour de la date de l'épisode |
| EF-17 | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | parcours (lieu, durée, service, médecin) et suivi transférable |
| EF-09 | Listes de travail éditables par unité ou clinique ambulatoire, spécialité médicale, usager | Le pharmacien d'unité voit sa liste ; il ajoute, retire, annote un usager | « Ajouter à une liste de travail » |
| EF-03 | Un dossier se consulte pendant qu'un autre utilisateur l'édite ; l'édition concurrente est détectée | Deux sessions : la lecture reste possible ; la seconde écriture concurrente reçoit 409 nommant l'auteur de la version courante (verrou optimiste `@Version`) | la fiche reste lisible pendant qu'une autre personne écrit ; une écriture concurrente affiche « Modifié entre-temps par une autre personne » |
| EF-28 | Surveillance qualitative de l'antibioprophylaxie chirurgicale | Choix, moment (avant incision), durée (≤ 24 h) jugés par règles configurables | section Antibioprophylaxie chirurgicale (saisie d'une chirurgie) |
| EF-13 | Documenter chaque intervention et en garder la trace (notes évolutives) | Intervention typée, résultat (acceptée, refusée, sans réponse), suivi daté ; historique immuable | accès aux interventions de l'usager, nouvelle intervention |

## Rôles et opérations

Matrice des opérations par rôle (colonnes : Pharm. ATB · Méd. infectio · Pharm. unité · Cons. PCI · Superutil. · Admin org. · Rapports · Superadmin) :

- `usager.lire` : Pharm. ATB, Méd. infectio, Pharm. unité, Cons. PCI, Superutil.
- `usager.identifiant.demasquer` (NAM) : Pharm. ATB, Méd. infectio, Pharm. unité — motif obligatoire, consigné avant divulgation.
- `ligne_temps.lire` : Pharm. ATB, Méd. infectio, Pharm. unité, Superutil. ; Cons. PCI en lecture.
- `liste_travail.gerer`, `suivi.transferer` : Pharm. ATB, Méd. infectio, Pharm. unité, Superutil.
- `intervention.creer` : Pharm. ATB, Méd. infectio, Pharm. unité.

## Zones de l'écran

Dans l'ordre de lecture (et de tabulation) :

1. Identité : nom, date de naissance, sexe ; identifiants masqués, bouton « Afficher <type> ».
2. Parcours : mouvements (admission, transfert, sortie), unité, médecin traitant ; spécialité, raison et diagnostic d'admission.
3. Alertes ouvertes de l'usager (livré, VM-27, avec `decision.alertes.lire`) : nombre annoncé, priorité, règle, motif, état (nouvelle, vue, reportée), lien vers les alertes filtrées.
4. Antibiotiques administrés : administré le, molécule, quantité, voie, fréquence, état (en vigueur, remplacée, annulée).
5. Ligne du temps : « Période précédente », « Période suivante », graphique (un jour par colonne) avec sa légende écrite, puis le tableau jour par jour.
6. Suivi de l'usager : responsable, « Ajouter à une liste de travail », « Prendre en charge le suivi », « Transférer le suivi ».
7. Antibiogrammes : culture, organisme, interprétation S/I/R écrite, versions.
8. Antibiotiques avant et pendant l'infection : date de l'épisode (raccourcis : dates de prélèvement), jours avant, jours pendant ; deux tableaux par fenêtre.
9. Antibioprophylaxie chirurgicale : cas saisis, « Saisir une chirurgie ».
10. Interventions : lien « Interventions de l'usager », « Nouvelle intervention pour cet usager ».

## États

| État | Présentation |
|---|---|
| Vide | Chaque section dit ce qui manque : « Aucune administration d'antibiotique reçue pour cet usager. », « Aucun antibiotique, aucune culture ni analyse suivie pour cette période. », « Aucun cas chirurgical. » |
| Chargement | Chaque section charge indépendamment ; une section en erreur n'empêche pas les autres. |
| Erreur | Bandeau `AlerteErreur` (`role="alert"`) qui dit quoi faire ; les filtres et la saisie sont conservés. |
| Refus | Une commande non permise est **absente** (jamais grisée) ; une route non permise mène au refus ; une donnée d'un autre organisme est introuvable (404). |
| Modale ouverte | Démasquage : avertissement de consignation, « Motif de la consultation », « Afficher la valeur » ; la valeur apparaît dans la modale, jamais dans l'URL ni la page. Autres modales : ajout à une liste, transfert du suivi, saisie et annulation d'une chirurgie. |

## Comportement responsive

390 px : sections l'une sous l'autre, tableaux en cartes, la ligne du temps devient son tableau jour par jour (une carte par jour). 768 px : idem, tableaux à défilement contenu. 1280 px : graphique de 7 jours. 1680 px : même structure, contenu plafonné. À toute largeur : aucun défilement horizontal de la page, aucune superposition hors de la modale.

## Accessibilité (WCAG 2.2 AA, SGQRI 008 3.0)

- Ordre de tabulation : identifiants (« Afficher ») → sections dans l'ordre de lecture ; chaque section porte un `h2`.
- Le graphique de la ligne du temps est une `figure` décrite ; les marqueurs (A, H, S, Pr, P, F, C) sont expliqués dans la légende écrite ; le tableau équivalent est atteignable (1.1.1, 1.3.1).
- Interprétation S/I/R écrite en toutes lettres, jamais la seule couleur (1.4.1).
- La consultation de la ligne du temps et chaque démasquage sont consignés (EF-34).
- Cibles d'au moins 44 px, 8 px au moins entre deux commandes (12 px dans la maquette) ; focus visible ; contraste du texte ≥ 4,5:1 et des limites de composant ≥ 3:1 (README §2.2).
- Contrôle automatique : entrée de l'écran dans `e2e/donnees/ecrans.json`, axe-core à 0 dans chaque état, aux 4 largeurs.

## Annotations

Pastilles violettes numérotées de la maquette (non affichées par l'application) :

1. Raison d'admission : vide tant que PV2-3 n'est pas lu (écart E-08, VM-19).
2. Section « Alertes ouvertes de l'usager » livrée après le parcours (écart E-11 comblé par VM-27).
