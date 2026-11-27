# Validation de l'appel d'offres SQCN-SRI-2026-5126-01 — à lire en premier

**Date de la revue :** 27 novembre 2026 · **Objet :** relire les quatre PDF de l'appel d'offres, en tirer les faits qui engagent,
et nommer ce qui conditionne la décision de soumissionner. Ce document fait foi sur l'état de validation ; les autres documents du
dossier y renvoient.

Conventions de statut : **[SOURCE]** cité d'un PDF · **[DÉDUCTION]** dérivé logiquement · **[PROPOSITION]** choix de conception ·
**[À VALIDER]** à obtenir du client. Références : `DV-x.y` = critère x.y du Devis (grille de conformité, numéro normalisé) ;
`RG-x.yy` = clause de la Régie ; `CT-x.yy` = clause du Contrat ; `FS-x` = Formulaire de soumission.

## 1. Corpus analysé

| Document | Pages | Converti dans `00_sources/` | Contenu |
|---|---:|---|---|
| Devis — Grille de conformité | 3 | [01_devis_criteres_conformite.md](../00_sources/01_devis_criteres_conformite.md) | **85 critères** en 6 sections, OUI/NON |
| Régie | 34 | [02_regie.md](../00_sources/02_regie.md) | Procédure, admissibilité, conformité, adjudication |
| Contrat de licence d'utilisation | 42 | [03_contrat.md](../00_sources/03_contrat.md) | Licence, soutien, sécurité, renseignements de santé, durée |
| Formulaire de soumission | 19 | [04_formulaire_soumission.md](../00_sources/04_formulaire_soumission.md) | Annexes à joindre, Bordereau de prix |

Le Devis **est** la grille de conformité : il n'y a pas de devis technique narratif distinct. Le besoin fonctionnel tient donc en
28 critères (section 2) qu'il faut interpréter à partir des pratiques d'antibiogouvernance du réseau (circulaire 2011-021, guide
de l'A.P.E.S. 2021) — voir [01_synthese_besoins_metier.md](01_synthese_besoins_metier.md).

## 2. Faits qui engagent

| Sujet | Valeur | Référence |
|---|---|---|
| Organisme public | Santé Québec — CISSS de la Côte-Nord (Baie-Comeau, Sept-Îles…) | [SOURCE] RG préambule |
| Objet | Licence d'utilisation d'un logiciel de **gestion des antibiotiques (antibiogouvernance)** et services accessoires | [SOURCE] RG 0.01.03, CT 1.00 |
| Date limite de dépôt | **17 décembre 2026, 13 h 30**, par le SEAO | [SOURCE] RG sommaire |
| Questions | Par courriel à la gestionnaire du dossier ; ignorées si posées **5 jours ouvrables ou moins** avant le dépôt (≈ 10 décembre) | [SOURCE] RG 1.03.01 |
| Adjudication | **Prix le plus bas** parmi les soumissions conformes ; contrat global | [SOURCE] RG 1.15.02, 1.15.05 |
| Conformité | Grille OUI/NON (annexe 7.00) ; biens non conformes aux spécifications = **rejet automatique** | [SOURCE] RG 1.06.17, 1.13.01 g) |
| Vérification | Essais, analyses et **démonstration** possibles (convocation 5 jours avant) | [SOURCE] RG 1.14.03 |
| Validité de l'offre | 60 jours, prolongeable de 15 | [SOURCE] RG 1.06.13 |
| Sûretés | Aucune garantie de soumission ni d'exécution | [SOURCE] RG 4.01, 4.02 |
| Durée du contrat | **3 ans**, sans option de renouvellement ; transition de 3 mois au prix en vigueur | [SOURCE] CT 15.01, 2.03 |
| Prix | Ferme pour la durée ; Bordereau : acquisition et installation, 5 interfaces, licences années 1 à 3 | [SOURCE] RG 2.02, FS annexe 2.00 |
| Renseignements | Personnels et **de santé** (Loi 25, loi R-22.1) ; engagement de confidentialité de chaque personne | [SOURCE] CT 10.14.03 |
| Hébergement | Au Canada, de préférence au Québec | [SOURCE] DV-4.21 |
| Audit | Droit d'audit annuel par un tiers (sécurité, hébergement, conformité MCN) | [SOURCE] DV-6.10, CT 10.14.02 e) |

## 3. Ce qui conditionne la décision de soumissionner

La grille est éliminatoire : un « NON » à un critère obligatoire, ou un « OUI » non démontrable, fait rejeter la soumission. Trois
critères ne dépendent pas de la qualité du logiciel mais de son **historique** et de **tiers** :

| Critère | Exigence | Situation de VinaMedic | Statut |
|---|---|---|---|
| **DV-1.2** | « Solution commerciale éprouvée et disponible sur le marché depuis **au moins 3 ans en production** » | Produit neuf : **non satisfait** au 17 décembre 2026 | ⛔ bloquant |
| **DV-4.1** | Certification **TGV** valide émise par Santé Québec, attestation officielle de la version, **EFVP** en annexe | Aucune certification TGV ; le processus de Santé Québec dépasse le délai de dépôt | ⛔ bloquant |
| **DV-3.4** | Soutien téléphonique ou Web **24 h sur 24, 7 jours sur 7**, en français | Engagement d'entreprise (dotation) | 🔶 à décider |

**[DÉDUCTION]** En soumissionnant seul avec un produit neuf, VinaMedic serait rejeté pour DV-1.2 et DV-4.1, quelle que soit la
qualité du logiciel. Trois voies sont ouvertes — décision de la direction, pas du dossier technique :

1. **Partenariat ou revente** (RG 1.06.18) avec un éditeur dont la solution est en production depuis 3 ans et certifiée TGV ;
   VinaMedic apporte les interfaces HL7 de la Côte-Nord, l'implantation et le soutien en français.
2. **Question à l'organisme** (avant le 10 décembre) : DV-1.2 et DV-4.1 peuvent-ils être satisfaits « au déploiement » plutôt
   qu'« au dépôt » ? La grille ne porte pas d'échéancier, contrairement à d'autres avis du réseau. → [Q-01, Q-02](../06_questions_client/01_questions_ouvertes.md)
3. **Ne pas soumissionner** sur cet avis et préparer le produit pour les avis suivants du réseau (même besoin, autres CISSS).

Le présent dossier documente la **solution VinaMedic** comme si la voie 2 ou 3 était retenue : analyse complète, architecture et
squelette prêts à développer. Il ne présume pas de la décision.

## 4. Ce que l'avis ne dit pas — questions à poser

| # | Sujet | Pourquoi | Référence |
|---|---|---|---|
| Q-01 | DV-1.2 : l'ancienneté de 3 ans est-elle celle du **produit** ou de l'**éditeur** ? Un revendeur peut-il s'en prévaloir ? | Conditionne la voie 1 | DV-1.2, RG 1.06.18 |
| Q-02 | DV-4.1 : une certification TGV **en cours** est-elle acceptée au dépôt ? | Conditionne toute nouvelle solution | DV-4.1 |
| Q-03 | Nombre d'utilisateurs, de lits et d'installations visés | Dimensionnement, licences (DV-6.7) | DV-5.10 |
| Q-04 | Versions et formats HL7 de GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence ; moteur d'interface de l'établissement | Prix des interfaces (Bordereau) | DV-2.20, DV-2.21 |
| Q-05 | Historique à reprendre (consommation, cultures) et profondeur | Antibiogrammes cumulés, tendances | DV-2.17, DV-2.24 |
| Q-06 | Dépôt des notes évolutives « au dossier de l'usager » : quel système (DSQ, dossier local, numérisation) ? | Intégration sortante non listée en DV-2.21 | DV-2.13 |
| Q-07 | Hébergement attendu : infonuagique (MCN) ou sur site de l'établissement ? | Architecture de déploiement | DV-4.2, DV-4.12 |
| Q-08 | Signature électronique : infrastructure à clés de l'établissement, ou signature applicative ? | DV-2.14 | DV-2.14 |

## 5. Synthèse de conformité de la solution proposée

Décompte du jugement critère par critère de [02_exigences/05_matrice_tracabilite.md](../02_exigences/05_matrice_tracabilite.md) :

| Section | Critères | Couverts par la conception | Engagement d'entreprise | Bloquants |
|---|---:|---:|---:|---:|
| 1 Généralités | 2 | 1 | 0 | 1 (DV-1.2) |
| 2 Exigences logicielles et techniques | 28 | 28 | 0 | 0 |
| 3 Formation, installation, soutien | 8 | 2 | 6 | 0 |
| 4 Sécurité, conformité, confidentialité | 23 | 19 | 3 | 1 (DV-4.1) |
| 5 Autres critères technologiques | 14 | 12 | 2 | 0 |
| 6 Exigences contractuelles | 10 | 4 | 6 | 0 |
| **Total** | **85** | **66** | **17** | **2** |
