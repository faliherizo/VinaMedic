# Feuille de route et responsabilités

## 1. Avant le dépôt (17 décembre 2026, 13 h 30)

| Date | Jalon | Responsable |
|---|---|---|
| 28 novembre | Décision de soumissionner : voie 1, 2 ou 3 ([validation §3](../01_analyse/03_validation_appel_offres.md)) | Direction |
| 3 décembre | Questions Q-01 à Q-08 transmises (limite pratique : 10 décembre, RG 1.03.01) | Chargé de soumission |
| 10 décembre | Grille de conformité remplie, preuves jointes ; Bordereau chiffré | Produit, finances |
| 15 décembre | Revue complète des documents à joindre ([03](../02_exigences/03_exigences_soumissionnaire.md) §3) ; signatures | Direction |
| 17 décembre | Dépôt sur le SEAO | Direction |

## 2. Construction du produit (lots)

| Lot | Contenu | Exigences |
|---|---|---|
| L0 Socle | Squelette repris de la plateforme : superadmin, organismes, identité (LDAPS, MFA), référentiels dynamiques, audit, vitrine, CI/CD DevSecOps, e2e, performance, intrusion | EF-01, 02, 30 à 34 |
| L1 Données cliniques | Intégration HL7 : ADT (eClinibase, Med-Urge, Stat-Urgence), pharmacie (GespharX), laboratoire et microbiologie (Softmic) | EF-21, 22, 25 |
| L2 Ligne du temps et listes | Ligne du temps de l'usager, listes de travail, suivis et transfert, parcours | EF-03, 09, 12, 17 |
| L3 Aide à la décision | Règles versionnées, dépistage, alertes (priorité, nouveauté, suppression, report), avertissements, antibioprophylaxie | EF-10, 11, 19, 23, 24, 28, 29 |
| L4 Interventions et notes | Interventions, modèles de notes, PDF/A, codes à barres, signature, dépôt | EF-13 à 16 |
| L5 Indicateurs | DDD, DOT, LOT ; antibiogrammes cumulés ; corrélations ; rapports préconfigurés et ad hoc ; exports | EF-04 à 08, 18, 26, 27 |
| L6 Mise en service | Recette avec l'établissement, formation, PRD/PCA, schéma des flux, journalisation documentée | ENF-18 à 21, 25 |

## 3. Rôles et responsabilités (DV-5.1, RACI)

| Activité | VINA | Établissement (DRI) | Équipe d'antibiogouvernance |
|---|---|---|---|
| Hébergement, mises à jour, correctifs | R/A | I | I |
| Interfaces côté systèmes sources | C | R/A | I |
| Configuration initiale (terminologie, règles) | R | C | A |
| Comptes, groupes AD | C | R/A | I |
| Formation des superutilisateurs | R/A | C | C |
| Validation des règles cliniques | C | I | R/A |
| Surveillance de la plateforme | R/A | I | — |
| Gestion des vulnérabilités (GMVI) | R | A | — |
