# Exigences fonctionnelles

Chaque exigence `EF-nn` découle d'un critère du Devis (`DV-x.y`) et porte un **critère d'acceptation vérifiable**, repris par un
scénario e2e (`e2e/donnees/exigences/*.json`) et un essai d'intégration. Le module est celui de
[03_architecture/01_architecture_solution.md](../03_architecture/01_architecture_solution.md) §3.

| ID | Exigence | Source | Critère d'acceptation | Module |
|---|---|---|---|---|
| **EF-01** | Toute l'interface est en français : libellés, boutons, aide, messages, exports | DV-1.1, 3.3 | Aucune chaîne en dur ; catalogue `fr-CA` complet (essai de couverture i18n) ; aide en ligne par écran | `socle`, frontend |
| **EF-02** | La terminologie de l'établissement est configurable : précautions additionnelles, abréviations des pathogènes et des antibiotiques, noms des surveillances et des secteurs | DV-2.1 | Un superutilisateur renomme une abréviation ; tous les écrans et rapports l'affichent sans redéploiement | `referentiel` |
| **EF-03** | Un dossier se consulte pendant qu'un autre utilisateur l'édite ; l'édition concurrente est détectée | DV-2.2 | Deux sessions : la lecture reste possible ; la seconde écriture concurrente reçoit 409 nommant l'auteur de la version courante (verrou optimiste `@Version`) | `suivi` |
| **EF-04** | Toute liste se filtre par plusieurs critères simultanés, chacun à valeurs multiples | DV-2.3 | Filtres combinés (unité × classe ATC × période × médecin) ; l'URL porte les filtres | frontend, `rapport` |
| **EF-05** | Rapports préconfigurés par les superutilisateurs et rapports ad hoc, produits en temps réel | DV-2.4 | Un superutilisateur enregistre un modèle ; un utilisateur l'exécute ; un utilisateur compose un rapport ad hoc | `rapport` |
| **EF-06** | Exports PDF et Excel (et CSV) de tout rapport | DV-2.5, 2.16 | Le fichier s'ouvre dans Excel avec filtres ; PDF/A lisible | `rapport` |
| **EF-07** | Rapports graphiques ; triés par antibiotique ou classe, médecin, unité, période ; sur les alertes, suggestions, interventions et leur suivi ; sur les profils de résistance et les pathogènes ciblés | DV-2.6 | Chaque type de rapport existe au catalogue et se vérifie sur un jeu de données connu | `rapport` |
| **EF-08** | Calcul et rapports DDD, DOT, LOT par période, unité, molécule, classe (ATC) ; types d'intervention et taux d'acceptation | DV-2.7 | Jeu de référence : valeurs attendues calculées à la main, égalité au centième | `consommation` |
| **EF-09** | Listes de travail éditables par unité ou clinique ambulatoire, spécialité médicale, usager | DV-2.8 | Le pharmacien d'unité voit sa liste ; il ajoute, retire, annote un usager | `suivi` |
| **EF-10** | Aide à la décision : identifier les situations qui demandent une intervention et suggérer une optimisation | DV-2.9 | Chaque règle du catalogue produit une alerte avec sa suggestion sur un cas déclencheur, aucune sur un cas témoin | `decision` |
| **EF-11** | Système d'alertes : liste, nouvelles du jour signalées, priorité (échelle), alertes impertinentes limitées, report à une date choisie | DV-2.10 | Priorité configurable ; « nouvelle » visible et annoncée (WCAG) ; suppression des doublons et délai de réarmement ; report remet l'alerte à la date | `decision` |
| **EF-12** | Ligne du temps de l'usager : antibiotiques (début, fin), cultures préliminaires et finales, FSC, CRP, créatinine, dosages | DV-2.11 | Les quatre familles de données apparaissent sur un même axe, au jour près | `suivi`, frontend |
| **EF-13** | Documenter chaque intervention et en garder la trace (notes évolutives) | DV-2.12 | Intervention typée, résultat (acceptée, refusée, sans réponse), suivi daté ; historique immuable | `intervention` |
| **EF-14** | Notes évolutives préétablies, éditables, avec suggestions ; impression, PDF, dépôt au dossier de l'usager | DV-2.13 | Modèle configurable → note générée → modifiée → PDF ; dépôt selon Q-06 | `intervention` |
| **EF-15** | Signature électronique : identité, contenu, date-heure, version, intégrité, piste d'audit | DV-2.14 | Toute modification après signature invalide l'empreinte ; la vérification nomme le signataire et l'heure | `intervention` |
| **EF-16** | Contenu minimal d'une note : no de dossier + code à barres, no d'admission + code à barres, NAM, nom et prénom (≥ 30 caractères), date de naissance, sexe, code de type de document + code à barres | DV-2.15 | Le PDF porte chaque champ ; les codes à barres (Code 128) se relisent par un lecteur | `intervention` |
| **EF-17** | Localiser l'usager en alerte et suivre son parcours (lieu, durée, service, médecin) ; corréler ; trier par caractéristiques ; exporter vers Excel ; transférer le suivi entre utilisateurs | DV-2.16 | Parcours depuis l'ADT ; tri par âge, sexe, spécialité, motif, durée ; transfert journalisé | `suivi` |
| **EF-18** | Antibiogrammes cumulés modulables et exportables par période | DV-2.17 | Premier isolat par patient et période (CLSI M39) ; seuil minimal d'isolats configurable ; export | `microbiologie` |
| **EF-19** | Conformité à la circulaire 2011-021 et au guide A.P.E.S. 2021 ; adaptation aux changements réglementaires | DV-2.18 | Indicateurs et règles exigés présents ; tout seuil ou définition est une donnée versionnée | `decision`, `referentiel` |
| **EF-20** | Gestion en temps réel d'un programme complet d'antibiogouvernance | DV-2.19 | Couverture des processus P1 à P6 | tous |
| **EF-21** | Interopérabilité HL7 avec les systèmes de l'établissement | DV-2.20 | Messages HL7 v2 reçus, acquittés (ACK), rejouables | `integration` |
| **EF-22** | Interfaces GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence | DV-2.21 | Un connecteur par système, paramétré (pas codé) ; jeu de messages de chaque système accepté | `integration` |
| **EF-23** | Dépistage des opportunités d'intervention selon des paramètres faciles à configurer | DV-2.22 | Un superutilisateur modifie un seuil par l'écran ; la règle s'applique dès sa date d'effet | `decision` |
| **EF-24** | Sélection des antibiotiques sous surveillance | DV-2.23 | Liste configurable ; une molécule retirée cesse d'alerter | `referentiel`, `decision` |
| **EF-25** | Consommation par patient au jour près : molécule, quantité administrée, fréquence, voie | DV-2.24 | Une administration HL7 se retrouve au jour près dans la ligne du temps et les calculs | `consommation` |
| **EF-26** | Antibiotiques pris avant une infection et pendant son traitement | DV-2.25 | Fenêtre « avant l'infection » paramétrable autour de la date de l'épisode | `consommation` |
| **EF-27** | Corrélations : résistance ↔ consommation ; consommation ↔ *C. difficile* ; résistance ↔ consommation par niveau (unité, installation) | DV-2.26 | Rapport de corrélation par niveau, sur données de référence | `rapport` |
| **EF-28** | Surveillance qualitative de l'antibioprophylaxie chirurgicale | DV-2.27 | Choix, moment (avant incision), durée (≤ 24 h) jugés par règles configurables | `decision` |
| **EF-29** | Avertissement lorsqu'une prescription ne respecte pas les paramètres définis | DV-2.28 | Une prescription hors paramètres produit un avertissement nommant le paramètre | `decision` |

## Exigences transversales issues de la sécurité (fonctionnelles pour l'utilisateur)

| ID | Exigence | Source | Critère d'acceptation | Module |
|---|---|---|---|---|
| **EF-30** | Authentification LDAPS / Active Directory, ou locale | DV-4.3, 4.5 | Les deux modes coexistent par organisme ; LDAP en clair refusé | `identite` |
| **EF-31** | Rôles (RBAC) ; révocation centralisée par rôle ou groupe AD | DV-4.4 | Retirer un groupe AD retire l'accès à la connexion suivante | `identite` |
| **EF-32** | Politique de mot de passe (≥ 8, majuscule, minuscule, chiffre, spécial) ; réinitialisation en libre-service | DV-4.6, 4.7 | Mot de passe faible refusé en le nommant ; lien de réinitialisation à usage unique, expirant | `identite` |
| **EF-33** | MFA si exposé à Internet | DV-4.17 | TOTP ou fédération ; obligatoire hors du réseau de l'établissement | `identite` |
| **EF-34** | Journalisation : accès, tentatives, modifications de données, actions administratives ; journaux immuables, accès restreint | DV-4.8, 4.9 | Chaîne d'empreintes ; toute altération détectée ; lecture réservée | `audit` |
