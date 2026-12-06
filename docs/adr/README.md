# Registre des décisions d'architecture (ADR)

Format **MADR** : contexte, options considérées, décision, conséquences. Un ADR accepté n'est jamais réécrit : une décision
qui change produit un nouvel ADR qui **remplace** l'ancien (statut « Remplacé par ADR NNNN »).

**Héritage du socle.** Les ADR 0001 à 0037 viennent du socle de la plateforme d'origine dont VinaMedic est issu (27 novembre 2026).
Les décisions propres aux modules non repris (canal SI-SPIN, contacts suivis comme portages, contexte clinique des cas, ventilation
par intervention, mortalité, alerte sur complication, statut de porteur : 0022, 0025, 0027, 0033, 0034, 0035, 0038) ont été retirées ;
leurs numéros ne sont pas réattribués. Les références aux récits et aux exigences de l'appel d'offres d'origine ont été retirées ou
remplacées par les critères `DV-x.y` de l'appel d'offres SQCN-SRI-2026-5126-01 ; une section « Reprise dans VinaMedic » dit, quand il
le faut, ce que la décision devient ici. Les nouvelles décisions de VinaMedic commencent à **0039**.

| N° | Décision | Statut |
|---|---|---|
| [0001](0001-monolithe-modulaire.md) | Monolithe modulaire Java / React, un module par contexte métier | Accepté |
| [0002](0002-ddd-clean-architecture-paquets.md) | DDD + Clean Architecture ; une responsabilité = un paquet | Accepté |
| [0003](0003-cqrs-sans-event-sourcing.md) | CQRS sans event sourcing | Accepté |
| [0004](0004-multi-locataire-base-partagee-rls.md) | Multi-tenant : base partagée, schéma par module, RLS forcée | Accepté |
| [0005](0005-configuration-dynamique-par-catalogues.md) | Aucune référence fonctionnelle figée : catalogues et configurations versionnés par tenant | Accepté |
| [0006](0006-identifiants-patient-configurables.md) | Identifiants patient configurables (NAS, NAM, dossier) chiffrés, empreinte, démasquage audité | Accepté |
| [0007](0007-permissions-codees-roles-configurables.md) | Permissions définies par le code, rôles et portées définis par le tenant | Accepté |
| [0008](0008-persistance-jdbc-liquibase.md) | Persistance `JdbcClient` + Liquibase, sans ORM | Accepté |
| [0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md) | Spring Data JPA (Hibernate 7) pour les nouveaux adaptateurs (entités `…Jpa`, dépôts `…Depot`) | Accepté |
| [0010](0010-images-conteneurs.md) | Images de conteneur : API, client (production / démo), E2E, performance | Accepté |
| [0011](0011-portee-plateforme-et-registre-des-tenants.md) | Portée « plateforme », registre des tenants sous RLS forcée, contrôle du tenant actif | Accepté |
| [0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md) | Unité de travail (port d'application) pour une commande qui écrit dans plusieurs modules | Accepté |
| [0013](0013-journal-de-configuration-par-interception.md) | Journal de configuration : annotation des commandes, aspect transactionnel, chaîne d'empreintes par tenant | Accepté |
| [0014](0014-notifications-par-boite-d-envoi.md) | Notifications courriel : boîte d'envoi préparée dans la transaction de l'événement, expédition planifiée verrouillée, SMTP de l'exploitation | Accepté |
| [0015](0015-purge-par-fonction-de-base-a-liste-blanche.md) | Rétention : purge par fonction `SECURITY DEFINER` à liste blanche, registre des purges en ajout seul | Accepté |
| [0016](0016-export-de-portabilite-par-catalogue.md) | Export de portabilité : lecture générique du catalogue sous la RLS du tenant, identifiants en clair par le module patient | Accepté |
| [0017](0017-destruction-d-un-tenant-par-fonction-de-plateforme.md) | Destruction d'un tenant : fonction de plateforme à double validation, attestation, sauvegardes en rotation bornée | Accepté |
| [0018](0018-connexion-de-demonstration-en-profil-local.md) | Connexion de démonstration en profil local (profils configurés), garde de session côté client | Accepté |
| [0019](0019-modules-activables-par-tenant.md) | Modules activables par tenant : permissions du module retirées à la résolution | Accepté |
| [0020](0020-catalogue-commercial-de-la-plateforme.md) | Catalogue commercial de la plateforme : schéma `plateforme`, offres, licences nommées | Accepté |
| [0021](0021-prefacturation-des-tenants.md) | Préfacturation des tenants : utilisation relevée au calcul, pièce conservée hors des données du tenant | Accepté |
| [0023](0023-lots-de-migration-hl7.md) | Migration des données historiques par lots HL7 rejoués dans la réception courante (à réviser avec Q-05 de SQCN) | Accepté |
| [0024](0024-modes-d-installation.md) | Deux modes d'installation (SaaS au Québec ou installation dédiée) ; choix ouvert pour SQCN (D-03, Q-07) | Accepté |
| [0026](0026-authentification-par-annuaire-ldap.md) | Authentification par l'annuaire Active Directory via Keycloak fédéré en LDAP (OIDC) | Remplacé en partie par [0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) |
| [0028](0028-bibliotheque-pdf-pdfbox.md) | Export PDF balisé (PDF/UA visé) produit par Apache PDFBox 3.0.8, police Noto Sans incorporée ; notes évolutives et rapports | Accepté |
| [0029](0029-aide-contextuelle-contenu-editeur-et-complement-du-tenant.md) | Aide contextuelle : contenu de l'éditeur dans les ressources du client, complément du tenant en configuration | Accepté |
| [0030](0030-reception-hl7-par-mllp.md) | Réception HL7 par MLLP : un écouteur par connecteur, tenant fixé par l'exploitant, accusés en mode original | Accepté |
| [0031](0031-archivage-dans-un-schema-dedie.md) | Archivage des données échues dans un schéma dédié, disposition clinique approuvée | Accepté |
| [0032](0032-profil-demographique-du-sejour.md) | Profil démographique du séjour figé à l'admission : code de sexe reçu et âge, jamais la naissance | Accepté |
| [0036](0036-fournisseur-identite-par-tenant.md) | Fournisseur d'identité OIDC par tenant, tenant déduit de l'émetteur | Accepté |
| [0037](0037-attribution-par-une-autre-personne.md) | Un rôle est attribué par une autre personne, sauf au démarrage du tenant | Accepté |
| [0039](0039-session-locale-signee-par-la-plateforme.md) | Connexion par compte local : session RS256 signée par la plateforme, révoquée par génération ; Argon2id | Accepté |
| [0040](0040-edition-concurrente-verrou-optimiste.md) | Édition concurrente : verrou optimiste versionné, `ETag` / `If-Match`, 428 sans version, 409 nommant l'auteur | Accepté |
| [0041](0041-referentiel-des-antimicrobiens-historique-en-ajout-seul.md) | Référentiel des antimicrobiens dans le module `pharmacie`, historique en ajout seul, verrou optimiste, dates au plus tôt aujourd'hui | Accepté |
| [0042](0042-administrations-hl7-correspondances-et-quarantaine-rejouable.md) | Administrations HL7 : correspondance médicament → antimicrobien par le référentiel (rôle `pharmacie.medicament`), clé connecteur + ORC-3, unicité en base et trace MSH-10 réservée, corrections RXA-21 ajoutées sans réécriture, quarantaine chiffrée rejouable et purgée, rejeu journalisé avec son effet | Accepté |
| [0043](0043-antibiogrammes-module-microbiologie-versions-en-ajout-seul.md) | Antibiogrammes : module `microbiologie` alimenté après le laboratoire, correspondance des antibiotiques par catalogue désigné, versions en ajout seul, interprétation S/I/R fermée | Accepté |
| [0044](0044-connexion-locale-nat-duree-absolue-garde-demarrage.md) | Connexion locale derrière le NAT des établissements (quotas, pare-feu), durée absolue de session, garde de démarrage en liste blanche ; complète 0039 | Accepté |
| [0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) | Annuaire Active Directory joint en LDAPS par l'API, rôles par groupe relus à chaque connexion ; second facteur TOTP hors des plages internes ; journal des accès ; remplace en partie 0026 | Accepté |
| [0046](0046-antibiogramme-cumule-calcule-a-la-lecture.md) | Antibiogramme cumulé (CLSI M39) calculé à la lecture en une requête agrégée, règles au domaine sous contrat partagé, paramètres du tenant en ajout seul, unité par les présences du parcours | Accepté |
| [0047](0047-consommation-calculee-a-la-lecture.md) | Consommation des antimicrobiens (DDD, DOT, LOT pour 1 000 jours-présence) calculée à la lecture, jamais stockée ; administrations non calculables comptées à part par motif ; lecture composée bornée (422 au-delà) | Accepté |
| [0048](0048-depistage-apres-validation-passage-quotidien-cle-usager-regle.md) | Dépistage (module `decision`) par boîte d'envoi transactionnelle (inscription dans la transaction de la réception, un usager par transaction à la consommation) plus un passage quotidien ; idempotence par verrou consultatif sur la clé usager × règle ; aucune rétroactivité des versions de règle | Accepté |
| [0049](0049-ligne-du-temps-composee-a-la-lecture.md) | Ligne du temps de l'usager composée à la lecture des ports publiés (aucune donnée copiée), mesures des analyses suivies retenues au laboratoire par catalogue désigné, consultation consignée avant la divulgation | Accepté |
| [0050](0050-lecture-composee-bornee.md) | Lecture composée bornée : annotation `@LectureComposeeBornee` qui énonce la borne réelle, admise par la règle de pagination ; composants hors des gestionnaires de requête | Accepté |
| [0051](0051-antibioprophylaxie-cas-chirurgical-saisi-conformite-a-la-lecture.md) | Antibioprophylaxie chirurgicale : cas chirurgical saisi dans `decision` faute d'interface (port `ActesChirurgicaux`), trois stratégies du registre du dépistage, conformité d'une période calculée à la lecture et bornée | Accepté |
| [0052](0052-interventions-historique-en-ajout-seul-alerte-traitee-par-port-publie.md) | Interventions (module `intervention`) : historique en ajout seul dont l'état courant n'est qu'une projection, correction par entrée motivée ; types et résultats = catalogues désignés ; alerte close « traitée » par le port de commande publié `TraitementAlertes` de `decision`, dans l'unité de travail de l'intervention ; piste d'audit au journal de preuve | Accepté |
| [0053](0053-listes-de-travail-composees-a-la-lecture.md) | Listes de travail composées à la lecture (séjours en cours de la portée ∪ ajoutés − retirés) ; seules les décisions du pharmacien sont conservées ; transfert du suivi journalisé dans la transaction | Accepté |
| [0054](0054-notes-evolutives-scellees-pdfa.md) | Notes évolutives : versions et signatures en ajout seul, signature après ressaisie du mot de passe, empreinte SHA-256 scellée Ed25519, PDF/A-2b balisé avec Code 128 | Accepté |
| [0055](0055-rapports-composes-par-sources-publiees.md) | Rapports composés à la lecture par des sources publiées (une stratégie par type), modèles préconfigurés à période fixe ou glissante, exports CSV / XLSX / PDF-A sans troncature | Accepté |
| [0056](0056-correlations-par-niveau-et-periode.md) | Corrélations consommation ↔ résistance ↔ événements par niveau et période : type de rapport de plus, seuil de publication respecté, coefficient de Pearson à partir de 3 points | Accepté |
| [0057](0057-reprise-du-referentiel-journalisee-dans-la-transaction.md) | Reprise du référentiel des antimicrobiens : DDD future annulée, DDD en vigueur corrigée, retrait programmé annulé — motivés, journalisés dans la même transaction, seule réécriture admise par le déclencheur de l'historique | Accepté |
| [0058](0058-durcissement-annuaire-avant-production.md) | Durcissement de l'annuaire avant production : ressaisies du mot de passe limitées et comptées, démarrage refusé sans mandataires de confiance ni réseau de la plateforme, réseaux d'annuaire hors boucle locale, métadonnées et VPC, écart de temps nommé | Accepté |
| [0059](0059-evenements-sans-culture-et-correlation-decalee.md) | Événements sans culture (toxines) : analyses d'événement et résultats positifs désignés par le tenant, comptés au premier événement par usager sur le périmètre des présences ; corrélation à décalage d'une période | Accepté |
| [0060](0060-depot-des-notes-par-strategie-du-tenant.md) | Dépôt des notes signées au dossier de l'usager par stratégie du tenant : aucun, HL7 MDM^T02/T10 par MLLP (réseaux permis), récupération par l'API avec accusé ; boîte d'envoi rejouable | Accepté |
| [0061](0061-signature-par-certificat-de-l-etablissement.md) | Signature des notes par le certificat de l'établissement (cachet ICP, PAdES) au choix du tenant, à côté du sceau de la plateforme | Accepté |
| [0062](0062-signature-des-notes-par-vinasign.md) | Signature des notes par VinaSign (empreinte cachetée et horodatée, vérifiée hors ligne), troisième stratégie ; contrat HTTP plutôt que SDK ; registre des scelleurs | Accepté |
| [0063](0063-annulation-d-admission-a11.md) | Annulation d'admission (ADT^A11) : séjour entier annulé, conservé, exclu des lectures (projection `annule_le`) ; suppression et validation humaine écartées | Accepté |
| [0064](0064-journal-des-acces-chaine-par-empreintes.md) | Journal des accès chaîné par empreintes, vérifié depuis le plus ancien maillon conservé (rétention) ; chaîne commune avec `audit`, déclencheur seul et ancrage externe écartés | Accepté |
| [0065](0065-filtre-par-unite-unite-courante-de-l-usager.md) | Filtre par unité des alertes et des interventions : unité où l'usager séjourne aujourd'hui, lue par le port publié `SejoursEnCours` ; unité du constat stockée et jointure directe sur `parcours` écartées | Accepté |

**Correspondance avec les normes de l'équipe.** Les [normes de développement](../normes/04-normes-de-developpement.md) sont communes
aux produits Vina et citent des ADR de la plateforme d'origine : « ADR 0025 » (une responsabilité = un paquet) correspond ici à
l'[ADR 0002](0002-ddd-clean-architecture-paquets.md) ; « ADR 0048 » (journalisation) et « ADR 0011 » (journal d'audit) sont
appliqués tels que décrits dans les normes §3.4 et dans l'[architecture logicielle §8](../architecture/02-architecture-logicielle.md#8-journalisation-audit-et-erreurs).
