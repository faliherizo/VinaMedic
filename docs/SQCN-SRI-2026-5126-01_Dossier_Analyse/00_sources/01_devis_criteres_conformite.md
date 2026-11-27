# Devis — Grille de conformité (SQCN-SRI-2026-5126-01)

> Conversion fidèle de `pdf/DEVIS - Critères de conformité SQCN-SRI-2026-5126-01.pdf` par `scripts/convertir_pdf_ao.py`. Colonnes « OUI/NON » et précisions à
> remplir par le soumissionnaire : vides ici. Le numéro **normalisé** est celui qu'emploie le dossier d'analyse ; le
> numéro **imprimé** est celui du PDF (virgules, 4.1/4.10 confondus).

| **1.1** | 1.1 | Solution disponible en français (doit être offerte entièrement en français, incluant les libellés des champs, les fonctions d’aide, les libellés de boutons, etc.) |
| **1.2** | 1.2 | Solution commerciale éprouvée et disponible sur le marché depuis au moins 3 ans en production. |

## 2. Exigences logicielles et techniques

| No | No imprimé | Critère de conformité |
|---|---|---|
| **2.1** | 2.1 | La solution proposée doit permettre une configuration correspondant à la terminologie utilisée dans l'établissement, par exemple : - Noms de précautions additionnelles - Abréviations des agents pathogènes et des antibiotiques - Noms des surveillances et noms des secteurs d'activité, etc. |
| **2.2** | 2.2 | Autoriser l'accès simultané à un dossier en consultation, tout en permettant un autre utilisateur d'être en mode édition/modification. |
| **2.3** | 2.3 | La solution doit avoir des fonctions de tri permettant d'inclure plusieurs filtres simultanément et de sélectionner plusieurs critères. |
| **2.4** | 2.4 | La solution doit proposer une capacité de production, en temps réel, de rapports préconfigurés sur la consommation d’antibiotiques selon des critères prédéfinis par les superutilisateurs, ainsi que de rapports produits manuellement, ad hoc, à l'aide de critères sélectionnés par les utilisateurs. |
| **2.5** | 2.5 | La solution doit permettre l’exportation des rapports sous différents formats : PDF, MS Excel, etc. |
| **2.6** | 2.6 | La solution doit pouvoir proposer des rapports sous différents formats : - Rapports graphiques; - Rapports triés selon différents paramètres (sans s'y limiter : antibiotiques ou classes d'antibiotiques particuliers, médecins ou unités de soins particuliers, périodes particulières); - Rapports sur les alertes de la solution, les suggestions d'optimisation et les interventions des utilisateurs ainsi que leur suivi (sans s'y limiter : nombre total, interventions acceptées ou refusées); - Rapports sur les profils généraux de résistance et sur des agents pathogènes ciblés, etc. |
| **2.7** | 2.7 | La solution doit inclure la surveillance quantitative de l'utilisation des antimicrobiens par le calcul et la production de rapports sur les DDD, DOT et LOT. Elle doit inclure la possibilité de moduler ces statistiques selon la période, les unités de soins, les molécules ou les classes de molécules (codes ATC). Elle doit inclure la production de statistiques et de rapports sur les types d'interventions et leur taux d'acceptation. |
| **2.8** | 2.8 | La solution doit pouvoir générer des listes de travail éditables dans un modèle décentralisé d'antibiogouvernance par unité de soins ou clinique ambulatoire, par spécialité médicale et par usager spécifique. |
| **2.9** | 2.9 | La solution doit permettre de soutenir l’optimisation de l’antibiothérapie à l’aide de mécanismes d’aide à la décision permettant d’identifier les situations nécessitant une intervention et de suggérer des options d’optimisation du traitement. |
| **2.10** | 2.10 | La solution doit inclure un système d'alertes (une liste avec une alerte de nouvelle entrée) identifiant les interventions à effectuer, la possibilité de prioriser les alertes (échelle de priorité), l'identification visuelle facile des nouvelles alarmes du jour, la limitation des alertes impertinentes et la possibilité de reporter dans le calendrier les alertes à une date ultérieure personnalisée. |
| **2.11** | 2.11 | La solution doit permettre une intégration visuelle des données de l'usager (par exemple, un graphique de Gantt ou une ligne du temps), incluant entre autres : - Dates de début et de fin des antibiotiques; - Résultats de microbiologie, tels que les résultats de cultures préliminaires et finaux; - Résultats d'hématologie, tels que des éléments de la formule sanguine complète; - Résultats de biochimie, tels que la protéine C réactive, la créatinine et les dosages d'antimicrobiens, sans s'y limiter. |
| **2.12** | 2.12 | La solution doit permettre de documenter les interventions réalisées par les équipes d’antibiogouvernance et d’en assurer la traçabilité, notamment au moyen de notes évolutives. |
| **2.13** | 2.13 | La solution doit permettre de générer des notes évolutives préétablies et éditables contenant des suggestions d'antibiogouvernance. Ces notes doivent être imprimables ou sauvegardées en PDF, selon le besoin, et déposées au dossier de l'usager. |
| **2.14** | 2.14 | La solution doit inclure une fonction de signature électronique (une fonction liant identité, contenu, date-heure et version, avec intégrité et piste d’audit) si elle produit des documents devant être signés. |
| **2.15** | 2.15 | Les notes évolutives doivent contenir minimalement les informations suivantes: - Numéro de dossier de l'usager + code à barres normalisé. - Numéro d'admission + code à barres normalisé. - Numéro d'assurance maladie - Nom de famille de l'usager (30 caractères minimum) - Prénom de l'usager (30 caractères minimum) - Date de naissance de l'usager - Sexe de l'usager - Code qui permet d'identifier le type de document (type d'examen, consultation, etc.) + code à barres normalisé. |
| **2.16** | 2.16 | La solution doit comporter les fonctionnalités suivantes : - Localiser les usagers faisant l'objet d'une alerte et permettre de suivre leur parcours hospitalier (lieu, durée, service, médecin traitant); - Établir des liens entre les différents domaines cités ci-dessus afin d'en détecter les corrélations; - Trier les usagers selon certaines caractéristiques physiologiques et contextuelles (p. ex. : sexe, âge, spécialité, raison de l'admission, durée de l'hospitalisation); - Permettre d'extraire des données dans Microsoft Excel et de créer des fichiers, des documents électroniques et des graphiques facilement utilisables et modifiables (p. ex. : couper, coller, exporter, filtrer, trier); - Permettre le transfert du suivi des usagers entre les utilisateurs. |
| **2.17** | 2.17 | Produire des antibiogrammes cumulés, exportables et modulables par l'utilisateur pour des périodes données. |
| **2.18** | 2.18 | Répondre aux exigences des normes et des règlements en vigueur : - La solution respecte la requête ministérielle (sections applicables selon les exigences énumérées dans le présent document) publiée dans la circulaire 2011-021; - La solution respecte le guide de pratique « Rôle du pharmacien d’établissement en infectiologie – Recommandations » (sections applicables selon les exigences énumérées dans le présent document), publié par l'Association des pharmaciens en établissement de santé en 2021; - La solution et ses fonctionnalités sont conçues pour s'adapter aux nouvelles exigences en cas de modification des lois, des politiques ou des règlements (circulaire ministérielle, cadre de référence du MSSS, POR d'Agrément Canada) concernant le suivi qualitatif et quantitatif des antimicrobiens. |
| **2.19** | 2.19 | La solution doit permettre la gestion en temps réel d’un programme complet d’antibiogouvernance |
| **2.20** | 2.20 | La solution doit être interopérable avec les systèmes d'information de l'établissement par l'entremise d'interfaces au format HL7 |
| **2.21** | 2.21 | La solution doit offrir l’intégration des interfaces suivantes : - Système de pharmacie (GespharX); - Laboratoire de microbiologie (SIL Provincial Softmic); - Système d'admission-départ-transfert (ADT eClinibase); - Système d'urgence de Baie-Comeau et de Sept-Îles (Med-Urge); - Système d'urgence des autres sites (Stat-Urgence). |
| **2.22** | 2.22 | La solution doit permettre le dépistage des opportunités d’intervention en antibiogouvernance, selon des paramètres faciles à configurer |
| **2.23** | 2.23 | La solution doit permettre la sélection de certains antibiotiques faisant l’objet de surveillance |
| **2.24** | 2.24 | La solution doit permettre d'intégrer l’ensemble de la consommation d’antibiotiques par patient, au jour près, selon le type d’antibiotique, la quantité administrée, la fréquence et la voie d’administration |
| **2.25** | 2.25 | La solution doit permettre de recueillir les antibiotiques pris par un patient dans la période précédant une infection ainsi qu’en traitement de cette infection ; |
| **2.26** | 2.26 | La solution doit permettre des corrélations entre : - Les profils de résistance des micro-organismes détectés dans les laboratoires et la consommation d’antibiotiques; - la consommation d’antibiotiques et la survenue d’infections nosocomiales comme le Clostridium difficile; - les profils de résistance et la consommation des antibiotiques, selon divers niveaux (unités de soins, installations, etc.) ; |
| **2.27** | 2.27 | La solution doit faciliter la surveillance qualitative de l’antibioprophylaxie lors d’interventions chirurgicales, telle qu'elle est requise par le MSSS et d'autres organismes. |
| **2.28** | 2.28 | La solution doit pouvoir émettre des avertissements lorsqu’une prescription d’antibiotiques ne respecte pas les paramètres définis |

## 3. Formation, installation et support

| No | No imprimé | Critère de conformité |
|---|---|---|
| **3.1** | 3.1 | Formation préalable des superutilisateurs, réalisée en français. |
| **3.2** | 3.2 | Documents d'accompagnement à la formation des superutilisateurs, en français. |
| **3.3** | 3.3 | Aide en ligne à l'utilisation de la solution, en français, pour les utilisateurs. |
| **3.4** | 3.4 | Soutien de type « assistance téléphonique » ou Web, offert en français, 24 h sur 24, 7 jours sur 7. |
| **3.5** | 3.5 | Le délai de réponse aux incidents critiques doit être de quatre (4) heures au maximum, sept (7) jours sur sept. Dans le cas d’un arrêt de service, le fournisseur doit assurer la remise en service dans un délai maximal de douze (12) heures. |
| **3.6** | 3.6 | Les délais de réponse et de résolution des incidents réguliers (non critiques), ainsi que le délai d’escalade, doivent être de 48 heures au maximum. |
| **3.7** | 3.7 | Le fournisseur doit offrir un soutien en français durant les heures ouvrables (de 8 h à 17 h, du lundi au vendredi). |
| **3.8** | 3.8 | Le fournisseur doit fournir une personne-ressource dédiée pour l’implantation. |

## 4. Exigences de sécurité, de conformité et de confidentialité

| No | No imprimé | Critère de conformité |
|---|---|---|
| **4.1** | 4,1 | La solution doit avoir une certification TGV (Trousse globale de vérification) valide, émise par Santé Québec, et le soumissionnaire doit fournir l’attestation officielle de conformité de la version ainsi que les preuves TGV. De plus, le fournisseur doit fournir en annexe le document EFVP (évaluation des facteurs relatifs à la vie privée). |
| **4.2** | 4,2 | Le fournisseur doit démontrer la conformité aux exigences ministérielles en matière d'infonuagique ainsi qu'à l'indication d'application IA-SI-2023-001-OP (mesures minimales de sécurité au regard des données lors de l'utilisation de solutions technologiques). |
| **4.3** | 4,3 | L'authentification des utilisateurs doit se faire par l'entremise du protocole LDAPS et le service Active Directory ou en mode local (gestion interne par l'administrateur / pilote de la solution) |
| **4.4** | 4,4 | La solution doit gérer les accès selon des profils attribués (RBAC). La révocation des accès à la solution doit être effectuée de manière centralisée et être fondée sur l'appartenance à un rôle ou à un groupe. |
| **4.5** | 4,5 | Un code utilisateur et un mot de passe sont nécessaires pour ouvrir une session dans la solution. |
| **4.6** | 4,6 | Authentification – Gestion et complexité des mots de passe La solution doit valider que le mot de passe : - A une longueur minimale de 8 caractères; - Comprend au moins une lettre majuscule, une lettre minuscule, un chiffre et un caractère spécial. |
| **4.7** | 4,7 | La solution doit disposer d'un mécanisme permettant à l'utilisateur de retrouver ou de réinitialiser lui-même son mot de passe oublié. |
| **4.8** | 4,8 | La solution doit permettre la journalisation des événements et des activités pertinentes, notamment les accès, les tentatives d’accès, les modifications aux données et les actions administratives, afin d’assurer la traçabilité et de soutenir les activités de sécurité et d’audit (p. ex. : enregistrer l'identité, la date et l'heure, le type d'activité et l'activité réalisée). |
| **4.9** | 4,9 | La solution doit permettre la gestion des utilisateurs à privilèges élevés : - Utilisation de comptes non privilégiés pour accéder à toute ressource ne nécessitant pas de droits d’accès privilégiés (séparation des identités d'utilisateur et d'administrateur); - Journalisation complète des activités des comptes à privilèges élevés; - Journalisation complète des changements apportés aux privilèges et aux droits d'accès; - Gestion de l'accès aux journaux (seuls les utilisateurs autorisés peuvent y accéder); - Aucune modification des entrées antérieures des journaux d'audit n'est permise. |
| **4.10** | 4,1 | La solution est compatible avec le fait que les utilisateurs ont des accès limités par défaut à l'Internet |
| **4.11** | 4,11 | Les utilisateurs n'ont pas de droits d’administration (administrateur local). La solution ne doit pas exiger de privilèges d’administration à l'exécution. |
| **4.12** | 4,12 | Le fournisseur devra faire usage du service F de la VGTI ainsi que de l’environnement sécurisé d’accès Netwrix Privilege Secure de l’établissement afin d’accéder à la solution. Aucune autre méthodologie ne sera autorisée. |
| **4.13** | 4,13 | L’établissement met en place un programme de détection des vulnérabilités. Lorsqu’une vulnérabilité est détectée dans la solution, le fournisseur doit collaborer avec l’établissement afin de la corriger dans les délais prescrits par le programme de gestion des menaces, des vulnérabilités et des incidents (GMVI). |
| **4.14** | 4,14 | Le fournisseur doit informer sans délai l’établissement lorsqu’une vulnérabilité importante, sévère ou critique est découverte et touche la solution. |
| **4.15** | 4,15 | La solution et ses composantes doivent être compatibles avec les solutions de protection des points de terminaison (EDR) en vigueur dans l’environnement technologique de l’établissement. À la date de l’appel d’offres, celles-ci comprennent notamment Microsoft Defender for Endpoint, Microsoft Defender for Server ainsi que Trend Micro Apex SaaS / Vision One. |
| **4.16** | 4,16 | Si en mode Web : Solution web permettant un accès sécurisé de type HTTPS. |
| **4.17** | 4,17 | Si en mode Web : La Solution doit fournir une authentification à facteurs multiples pour l’authentification de ses usagers dans le cas d’une exposition à Internet |
| **4.18** | 4,18 | La solution doit être pleinement fonctionnelle sur postes Windows 11 avec Microsoft Edge et Google Chrome (versions à jour). |
| **4.19** | 4,19 | Tous les exécutables, bibliothèques (DLL), installateurs (MSI/EXE), services Windows, extensions de navigateur et composants logiciels fournis doivent être signés numériquement à l'aide d'un certificat de signature de code valide émis par une autorité de certification reconnue. Le fournisseur doit maintenir la validité de ses certificats pendant toute la durée du contrat. |
| **4.20** | 4.20 | La solution doit être compatible avec l’environnement technologique de l’Organisme public (réseau sécurisé RSSS, postes Windows, appareils mobiles iOS/Android). |
| **4.21** | 4,21 | Toutes les données doivent être hébergées et traitées au Canada, en privilégiant, lorsque possible, une localisation au Québec. |
| **4.22** | 4,22 | La solution doit établir une stratégie assurant l'intégrité et la cohérence des données en transit et au repos. |
| **4.23** | 4,23 | La solution doit avoir une stratégie de chiffrement des données au repos et en transit. |

## 5. Autres critères technologiques

| No | No imprimé | Critère de conformité |
|---|---|---|
| **5.1** | 5,1 | Les rôles et les responsabilités de chaque partie impliquée dans le déploiement et l'exploitation de la solution doivent être documentés et diffusés avant le début des travaux. |
| **5.2** | 5,2 | Le fournisseur doit pouvoir effectuer la maintenance et le soutien de la solution et ses composants logiciels, ainsi qu'offrir un support applicatif, en accord avec les rôles et responsabilités documentés. |
| **5.3** | 5,3 | Le fournisseur de la solution doit présenter à l'établissement la nomenclature logicielle de la solution (SBOM). |
| **5.4** | 5,4 | Tous les composants logiciels de la solution doivent être d'actualité et sous support par leurs manufacturiers respectifs. |
| **5.5** | 5,5 | Les rustines de sécurité de tous les composants logiciels de la solution doivent pouvoir être installées périodiquement. |
| **5.6** | 5,6 | Aucun composant de la solution ne doit faire l'objet d'un avis de fin de soutien, de vente ou de vie de la part de son manufacturier dans les 365 jours suivant la date de déploiement prévue dans l'établissement. |
| **5.7** | 5,7 | La solution doit être en mesure d'évoluer de concert avec le cycle de vie des plateformes technologiques qui la composent et le fournisseur doit être en mesure de procéder à une mise à niveau avant qu'une plateforme utilisée ne devienne désuète. |
| **5.8** | 5,8 | La solution doit pouvoir se rétablir sans intervention majeure après une interruption passagère du réseau ou le redémarrage inopiné ou volontaire d'un serveur. Si des actions particulières doivent être prises pour arrêter ou démarrer les composantes, elles doivent être clairement documentées. |
| **5.9** | 5,9 | Les besoins de surveillance de la solution doivent être pris en charge par le fournisseur ou communiqués à l'équipe informatique qui en assurera le suivi. |
| **5.10** | 5,1 | Les besoins en ressources informatiques de la solution, ainsi qu'une projection de leur croissance dans le temps en fonction du scénario d'utilisation, doivent être clairement communiqués à l'équipe informatique de l'établissement. |
| **5.11** | 5,11 | La solution doit offrir au moins un mode d'accès permettant une expérience utilisateur acceptable sur un réseau étendu (WAN) présentant une latence moyenne de 25 ms. |
| **5.12** | 5,12 | Un plan de protection des données et un plan de recouvrement en cas de désastre doivent être documentés avant la mise en service de la solution. |
| **5.13** | 5,13 | Un schéma des flux réseau de la solution doit être disponible. Le schéma devra comporter les informations nécessaires à la configuration des pare-feu de l'établissement. |
| **5.14** | 5,14 | Les connexions sortantes vers Internet à partir du réseau de l'établissement doivent être documentées et doivent obligatoirement utiliser le serveur proxy. |

## 6. Exigences contractuelles

| No | No imprimé | Critère de conformité |
|---|---|---|
| **6.1** | 6,1 | Le fournisseur doit respecter la Loi sur la gouvernance et l'encadrement des renseignements personnels du secteur public (Loi 25). |
| **6.2** | 6,2 | Le fournisseur de la solution doit transmettre à l'établissement, le cas échéant, tout document relatif à sa conformité à des normes de sécurité reconnues (p. ex. : ISO 27001, SOC 2, HIPAA, etc.). |
| **6.3** | 6,3 | La solution doit répondre aux normes de sécurité courantes pour toutes les technologies utilisées. Notamment, mais sans s’y limiter : HTTPS/SSL — TLS 1.2 au minimum. Les langages et les cadres applicatifs utilisés doivent être dans leur version la plus récente et la plus sécuritaire. |
| **6.4** | 6,4 | Le fournisseur doit maintenir un plan régulier de mises à jour de sécurité et de correction des vulnérabilités pour les composants (y compris l’application mobile), et aviser l’acquéreur immédiatement lors de la divulgation d’une vulnérabilité exploitable. Les correctifs critiques doivent être déployés dans un délai maximal de 30 jours. |
| **6.5** | 6,5 | Le fournisseur doit mettre en œuvre et maintenir un cycle de développement logiciel sécurisé (SSDLC) intégrant analyse de risques, tests de sécurité et gestion des vulnérabilités tout au long du cycle de vie. |
| **6.6** | 6,6 | Le fournisseur doit fournir, avant la mise en production, la documentation décrivant les mécanismes de journalisation de la solution, notamment les événements journalisés, les informations consignées, les modalités d’accès aux journaux ainsi que les mécanismes de conservation et d’exploitation des journaux. |
| **6.7** | 6,7 | À titre indicatif et sans que cela serve à l'adjudication, le soumissionnaire doit indiquer le prix unitaire de chaque licence additionnelle ainsi que les modalités de tarification applicables à l’augmentation du nombre de licences. |
| **6.8** | 6,8 | Le prix de la soumission doit inclure un plan complet de déploiement et d’accompagnement des utilisateurs, y compris la formation initiale et la mise à disposition du matériel de formation en français. |
| **6.9** | 6,9 | À titre indicatif et sans que cela serve à l'adjudication, le soumissionnaire doit indiquer le prix des formations autres que la formation initiale, laquelle doit être incluse dans le prix de la soumission. Ces prix doivent inclure, le cas échéant, les frais de transport, d’hébergement et de subsistance. |
| **6.10** | 6.10 | L'organisme public détient un droit d'audit annuel, réalisé par un tiers indépendant désigné par l'organisme public, sur préavis raisonnable de 30 jours. L'audit porte sur le respect par le fournisseur des engagements relatifs à : - la sécurité de l'information; - l'hébergement des données (localisation); - le traitement des renseignements personnels et de santé; - la conformité aux exigences du MCN. Les frais d'audit sont à la charge de l'organisme public, sauf en cas de non-conformité avérée, auquel cas ils sont à la charge du fournisseur. Le fournisseur doit collaborer pleinement à l'audit et fournir tous les documents et accès requis. |
