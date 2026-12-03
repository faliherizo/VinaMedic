# Analyse métier — dépôt des notes évolutives au dossier de l'usager et signature (DV-2.13, DV-2.14)

> Analyse de l'éditeur (2 décembre 2026), rédigée **sans les réponses du client** aux questions Q-06 et Q-08
> ([questions ouvertes](../SQCN-SRI-2026-5126-01_Dossier_Analyse/06_questions_client/01_questions_ouvertes.md)). Elle ne modifie pas
> le dossier d'analyse de l'appel d'offres, qui fait foi sur le besoin ; elle en tire une solution qui sert **toutes** les réponses
> plausibles. Décisions : [ADR 0060](../adr/0060-depot-des-notes-par-strategie-du-tenant.md),
> [ADR 0061](../adr/0061-signature-par-certificat-de-l-etablissement.md). Stories : [VM-13c](../stories/VM-13c.md),
> [VM-13d](../stories/VM-13d.md).

## 1. Ce que le devis exige

| Critère | Texte (extrait) | Nature |
|---|---|---|
| DV-2.13 | « Ces notes doivent être imprimables ou sauvegardées en PDF, selon le besoin, **et déposées au dossier de l'usager**. » | OUI/NON de la grille : le dépôt n'est pas facultatif |
| DV-2.14 | « fonction de signature électronique (liant identité, contenu, date-heure et version, avec intégrité et piste d'audit) » | OUI/NON |
| DV-2.15 | Contenu minimal : n° de dossier, n° d'admission, NAM, nom, prénom, naissance, sexe, **code de type de document**, codes à barres | Les métadonnées du dépôt |

Le Bordereau prévoit **cinq interfaces** ; aucune n'est une interface sortante de documents. Le dépôt doit donc s'appuyer sur ce que
l'établissement possède déjà, sans exiger un développement de sa part.

## 2. Acteurs et parcours

| Acteur | Attente |
|---|---|
| Pharmacienne d'antibiogouvernance | Signer sa note une fois ; qu'elle **apparaisse au dossier** sans ressaisie ni impression-numérisation |
| Médecin traitant, équipe de soins | Lire la note dans le dossier clinique qu'ils consultent déjà (DCI ou dossier numérisé), avec la mention de signature |
| Archiviste médicale (gestion de l'information) | Classer la note par **type de document**, no de dossier et no d'admission ; retrouver la version qui fait foi |
| Pilote des interfaces de l'établissement | Recevoir un flux normalisé dans son moteur d'interface ; être alerté d'un échec ; pouvoir rejouer |
| Responsable de la sécurité | Savoir qui a divulgué quoi, quand, vers où ; aucune donnée hors du réseau convenu |

Parcours cible : **rédiger → signer → déposer automatiquement → accuser réception**. Une note modifiée puis re-signée est déposée
à nouveau comme **remplacement** de la précédente ; le dossier garde la version qui fait foi et son historique.

## 3. Où déposer : les réponses possibles à Q-06

| Cible | Moyen | Pratique observée dans les établissements du RSSS | Retenu |
|---|---|---|---|
| Dossier clinique informatisé (DCI) local, par le **moteur d'interface** de l'établissement | **HL7 v2.5 MDM^T02** (document original) et **MDM^T10** (remplacement), PDF en base64 dans une OBX de type ED, transport **MLLP** (TLS si offert) | Voie usuelle des comptes rendus et notes produits par les systèmes départementaux ; le moteur route vers le DCI ou l'archivage | **Oui** — stratégie `HL7_MDM` |
| Système de **numérisation** ou d'archivage documentaire | Fichier PDF + métadonnées (dossier, admission, type de document, version) que l'établissement **récupère** | Fréquent là où le DCI ne reçoit pas de HL7 entrant de documents | **Oui** — stratégie `RECUPERATION` : une API que le système de l'établissement interroge, avec accusé |
| **Dossier santé Québec (DSQ)** | Échanges certifiés auprès des gestionnaires provinciaux | Le DSQ verse des domaines définis (médicaments, laboratoire, imagerie, immunisation…) ; une note évolutive d'antibiogouvernance n'en relève pas, et le versement exige une certification provinciale hors de portée d'un fournisseur départemental | **Non** — nommé ; ajoutable comme stratégie si le client le confirme (ADR 0060) |
| Aucun dépôt automatique | Impression ou PDF déposé à la main | Situation transitoire | **Oui** — stratégie `AUCUN`, valeur par défaut d'un tenant neuf |

Le choix appartient **au tenant** (un CISSS n'est pas l'autre) et se fait à l'implantation, sans changer le logiciel (ADR 0005).
Pousser un fichier dans le réseau de l'établissement (SFTP, partage) est écarté : il ouvrirait un flux entrant de la plateforme
infonuagique vers le réseau clinique, que l'établissement devrait autoriser ; la récupération inverse le sens et garde
l'établissement maître de son pare-feu.

### Règles de gestion

- **R-1** — Seule une note **signée** est déposée ; un brouillon ne quitte jamais VinaMedic.
- **R-2** — Chaque signature crée **un dépôt** (version signée) ; la première version déposée est un original, les suivantes des
  remplacements qui citent le document original.
- **R-3** — Le dépôt porte le contenu minimal de DV-2.15 et le PDF/A de la version signée ; c'est une **divulgation** consignée au
  journal de preuve (comme l'impression).
- **R-4** — `HL7_MDM` : déposé à l'accusé `AA` du moteur ; `AE`/`AR`, délai dépassé ou connexion refusée → nouvel essai, au plus 5,
  puis **échec** visible et rejouable par la personne qui administre les interfaces.
- **R-5** — `RECUPERATION` : déposé quand le système de l'établissement **accuse** la récupération ; un document non récupéré reste
  proposé.
- **R-6** — Un changement de stratégie ne touche pas les dépôts déjà créés.
- **R-7** — Aucun identifiant ni contenu clinique dans les journaux techniques, les URL ni les messages d'erreur.

## 4. Signer : les réponses possibles à Q-08

| Option | Ce qu'elle exige | Valeur probante | Retenu |
|---|---|---|---|
| **Sceau de la plateforme** après ré-authentification (livré, ADR 0054) | Rien de l'établissement | Lie identité (ré-authentification), contenu, heure, version ; intégrité vérifiable par VinaMedic | **Oui** — stratégie `PLATEFORME`, par défaut |
| **Cachet de l'établissement** : certificat X.509 délivré par l'infrastructure à clés (ICP) de l'établissement à la plateforme | Un certificat et sa clé (PKCS#12) remis au coffre ; l'AC de confiance | Le PDF déposé porte une signature **PAdES** vérifiable par tout lecteur PDF et par le DCI ; l'identité de la personne reste établie par la ré-authentification et inscrite dans la signature | **Oui** — stratégie `ETABLISSEMENT` |
| **Cachet VinaSign** (plateforme de signature de Vina IT Solution, mode empreinte) | Une organisation VinaSign par tenant et son application cliente (clé au coffre) | Seule l'empreinte part ; CMS cacheté et **horodaté RFC 3161**, PDF PAdES vérifiable par tout lecteur ; l'identité de la personne reste établie par la ré-authentification | **Oui** — stratégie `VINASIGN` (ADR 0062) |
| **Signature personnelle** par la carte à puce ICP du professionnel | Intergiciel sur chaque poste, lecteur de carte | Non répudiation individuelle | **Non** pour l'instant — exige un composant installé sur les postes, contraire au SaaS sans installation ; nommé (ADR 0061) |

### Règles de gestion

- **R-8** — Quelle que soit la stratégie, la personne **ressaisit son mot de passe** au moment de signer (ADR 0054) ; la signature
  nomme la personne, l'heure, la version et l'empreinte.
- **R-9** — `ETABLISSEMENT` : la signature est refusée si le certificat est **expiré** ou **pas encore valide** à l'instant de signer
  (code stable, aucune signature partielle) ; une note signée reste vérifiable après expiration (la validité s'apprécie à l'instant
  de la signature).
- **R-10** — Une note signée sous une stratégie se vérifie sous cette stratégie, même si le tenant en change ensuite.
- **R-11** — `VINASIGN` : seule l'**empreinte** SHA-256 de la forme canonique quitte VinaMedic (aucune donnée de santé) ; VinaSign
  injoignable ou en erreur : la signature est refusée temporairement (code stable, réessai annoncé), aucune signature partielle.
- **R-12** — Le cachet rendu par VinaSign est **vérifié avant d'être retenu** : il doit sceller cette empreinte et émaner d'un cachet
  déclaré de confiance ; sinon, refus comme en R-11.
- **R-13** — Une note scellée par VinaSign se vérifie **sans appeler VinaSign** : l'empreinte, la signature et le certificat du cachet
  suffisent, même si VinaSign est indisponible ou a cessé de l'être.

## 5. Risques et réponses

| Risque | Réponse |
|---|---|
| Le client répond « DSQ » | Stratégie de plus derrière le même port ; aucune reprise des notes (les dépôts sont rejouables) |
| Le moteur d'interface n'accepte pas le PDF en base64 (taille) | PDF/A compact (polices en sous-ensemble) ; borne de 5 Mo vérifiée avant l'envoi, échec explicite sinon |
| Certificat révoqué | Hors ligne : la révocation n'est pas consultée par la plateforme (pas d'accès OCSP depuis le réseau clinique) ; nommé, à confirmer avec l'établissement |
| Moteur indisponible longtemps | Boîte d'envoi persistante ; nouveaux essais espacés ; échec visible ; rejeu |
