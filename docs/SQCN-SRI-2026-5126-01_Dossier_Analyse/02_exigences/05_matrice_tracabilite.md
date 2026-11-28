# Matrice de traçabilité — 85 critères du Devis

> **Fichier généré** par `scripts/construire_matrice_tracabilite.py`. Ne pas l'éditer : corriger le jugement dans le
> script, puis régénérer. Exigences : [01](01_exigences_fonctionnelles.md), [02](02_exigences_non_fonctionnelles.md).

## Décompte

| Section | Critères | ✅ Conception | 🔶 Engagement | ⛔ Bloquant |
|---|---:|---:|---:|---:|
| 1 Généralités | 2 | 1 | 0 | 1 |
| 2 Exigences logicielles et techniques | 28 | 28 | 0 | 0 |
| 3 Formation, installation et support | 8 | 2 | 6 | 0 |
| 4 Sécurité, conformité et confidentialité | 23 | 19 | 3 | 1 |
| 5 Autres critères technologiques | 14 | 12 | 2 | 0 |
| 6 Exigences contractuelles | 10 | 4 | 6 | 0 |
| **Total** | **85** | **66** | **17** | **2** |

**Conception** : la solution le satisfait par construction, une preuve automatisée le vérifie. **Engagement** :
une obligation de l'entreprise (dotation, contrat, document), hors logiciel. **Bloquant** : non satisfaisable
au dépôt — voir [validation §3](../01_analyse/03_validation_appel_offres.md).

## 1. Généralités

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-1.1** | Solution disponible en français (doit être offerte entièrement en français, incluant les libellés des champs, les fonctions d’aide, les libellés de boutons, etc.) | ✅ Conception | EF-01 | socle, frontend | Catalogue fr-CA complet ; essai i18n |
| **DV-1.2** | Solution commerciale éprouvée et disponible sur le marché depuis au moins 3 ans en production. | ⛔ Bloquant | — | Direction | 3 ans en production : impossible pour un produit neuf (validation §3) |

## 2. Exigences logicielles et techniques

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-2.1** | La solution proposée doit permettre une configuration correspondant à la terminologie utilisée dans l'établissement, par exemple : - Noms de précautions additionnelles - Abréviations des agents pathogènes et des antib… | ✅ Conception | EF-02 | referentiel, pharmacie | Scénario e2e de l'exigence |
| **DV-2.2** | Autoriser l'accès simultané à un dossier en consultation, tout en permettant un autre utilisateur d'être en mode édition/modification. | ✅ Conception | EF-03 | suivi | Scénario e2e de l'exigence |
| **DV-2.3** | La solution doit avoir des fonctions de tri permettant d'inclure plusieurs filtres simultanément et de sélectionner plusieurs critères. | ✅ Conception | EF-04 | rapport | Scénario e2e de l'exigence |
| **DV-2.4** | La solution doit proposer une capacité de production, en temps réel, de rapports préconfigurés sur la consommation d’antibiotiques selon des critères prédéfinis par les superutilisateurs, ainsi que de rapports produit… | ✅ Conception | EF-05 | rapport | Scénario e2e de l'exigence |
| **DV-2.5** | La solution doit permettre l’exportation des rapports sous différents formats : PDF, MS Excel, etc. | ✅ Conception | EF-06 | rapport | Scénario e2e de l'exigence |
| **DV-2.6** | La solution doit pouvoir proposer des rapports sous différents formats : - Rapports graphiques; - Rapports triés selon différents paramètres (sans s'y limiter : antibiotiques ou classes d'antibiotiques particuliers, m… | ✅ Conception | EF-07 | rapport | Scénario e2e de l'exigence |
| **DV-2.7** | La solution doit inclure la surveillance quantitative de l'utilisation des antimicrobiens par le calcul et la production de rapports sur les DDD, DOT et LOT. Elle doit inclure la possibilité de moduler ces statistique… | ✅ Conception | EF-08 | consommation | Scénario e2e de l'exigence |
| **DV-2.8** | La solution doit pouvoir générer des listes de travail éditables dans un modèle décentralisé d'antibiogouvernance par unité de soins ou clinique ambulatoire, par spécialité médicale et par usager spécifique. | ✅ Conception | EF-09 | suivi | Scénario e2e de l'exigence |
| **DV-2.9** | La solution doit permettre de soutenir l’optimisation de l’antibiothérapie à l’aide de mécanismes d’aide à la décision permettant d’identifier les situations nécessitant une intervention et de suggérer des options d’o… | ✅ Conception | EF-10 | decision | Scénario e2e de l'exigence |
| **DV-2.10** | La solution doit inclure un système d'alertes (une liste avec une alerte de nouvelle entrée) identifiant les interventions à effectuer, la possibilité de prioriser les alertes (échelle de priorité), l'identification v… | ✅ Conception | EF-11 | decision | Scénario e2e de l'exigence |
| **DV-2.11** | La solution doit permettre une intégration visuelle des données de l'usager (par exemple, un graphique de Gantt ou une ligne du temps), incluant entre autres : - Dates de début et de fin des antibiotiques; - Résultats… | ✅ Conception | EF-12 | suivi | Scénario e2e de l'exigence |
| **DV-2.12** | La solution doit permettre de documenter les interventions réalisées par les équipes d’antibiogouvernance et d’en assurer la traçabilité, notamment au moyen de notes évolutives. | ✅ Conception | EF-13 | intervention | Scénario e2e de l'exigence |
| **DV-2.13** | La solution doit permettre de générer des notes évolutives préétablies et éditables contenant des suggestions d'antibiogouvernance. Ces notes doivent être imprimables ou sauvegardées en PDF, selon le besoin, et déposé… | ✅ Conception | EF-14 | intervention | Scénario e2e de l'exigence |
| **DV-2.14** | La solution doit inclure une fonction de signature électronique (une fonction liant identité, contenu, date-heure et version, avec intégrité et piste d’audit) si elle produit des documents devant être signés. | ✅ Conception | EF-15 | intervention | Scénario e2e de l'exigence |
| **DV-2.15** | Les notes évolutives doivent contenir minimalement les informations suivantes: - Numéro de dossier de l'usager + code à barres normalisé. - Numéro d'admission + code à barres normalisé. - Numéro d'assurance maladie - … | ✅ Conception | EF-16 | intervention | Scénario e2e de l'exigence |
| **DV-2.16** | La solution doit comporter les fonctionnalités suivantes : - Localiser les usagers faisant l'objet d'une alerte et permettre de suivre leur parcours hospitalier (lieu, durée, service, médecin traitant); - Établir des … | ✅ Conception | EF-17 | suivi | Scénario e2e de l'exigence |
| **DV-2.17** | Produire des antibiogrammes cumulés, exportables et modulables par l'utilisateur pour des périodes données. | ✅ Conception | EF-18 | microbiologie | Scénario e2e de l'exigence |
| **DV-2.18** | Répondre aux exigences des normes et des règlements en vigueur : - La solution respecte la requête ministérielle (sections applicables selon les exigences énumérées dans le présent document) publiée dans la circulaire… | ✅ Conception | EF-19 | decision, referentiel | Scénario e2e de l'exigence |
| **DV-2.19** | La solution doit permettre la gestion en temps réel d’un programme complet d’antibiogouvernance | ✅ Conception | EF-20 | tous | Scénario e2e de l'exigence |
| **DV-2.20** | La solution doit être interopérable avec les systèmes d'information de l'établissement par l'entremise d'interfaces au format HL7 | ✅ Conception | EF-21 | integration, microbiologie | Scénario e2e de l'exigence |
| **DV-2.21** | La solution doit offrir l’intégration des interfaces suivantes : - Système de pharmacie (GespharX); - Laboratoire de microbiologie (SIL Provincial Softmic); - Système d'admission-départ-transfert (ADT eClinibase); - S… | ✅ Conception | EF-22 | integration, microbiologie | Scénario e2e de l'exigence |
| **DV-2.22** | La solution doit permettre le dépistage des opportunités d’intervention en antibiogouvernance, selon des paramètres faciles à configurer | ✅ Conception | EF-23 | decision | Scénario e2e de l'exigence |
| **DV-2.23** | La solution doit permettre la sélection de certains antibiotiques faisant l’objet de surveillance | ✅ Conception | EF-24 | referentiel | Scénario e2e de l'exigence |
| **DV-2.24** | La solution doit permettre d'intégrer l’ensemble de la consommation d’antibiotiques par patient, au jour près, selon le type d’antibiotique, la quantité administrée, la fréquence et la voie d’administration | ✅ Conception | EF-25 | consommation | Scénario e2e de l'exigence |
| **DV-2.25** | La solution doit permettre de recueillir les antibiotiques pris par un patient dans la période précédant une infection ainsi qu’en traitement de cette infection ; | ✅ Conception | EF-26 | consommation | Scénario e2e de l'exigence |
| **DV-2.26** | La solution doit permettre des corrélations entre : - Les profils de résistance des micro-organismes détectés dans les laboratoires et la consommation d’antibiotiques; - la consommation d’antibiotiques et la survenue … | ✅ Conception | EF-27 | rapport | Scénario e2e de l'exigence |
| **DV-2.27** | La solution doit faciliter la surveillance qualitative de l’antibioprophylaxie lors d’interventions chirurgicales, telle qu'elle est requise par le MSSS et d'autres organismes. | ✅ Conception | EF-28 | decision | Scénario e2e de l'exigence |
| **DV-2.28** | La solution doit pouvoir émettre des avertissements lorsqu’une prescription d’antibiotiques ne respecte pas les paramètres définis | ✅ Conception | EF-29 | decision | Scénario e2e de l'exigence |

## 3. Formation, installation et support

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-3.1** | Formation préalable des superutilisateurs, réalisée en français. | 🔶 Engagement d'entreprise | ENF-25 | Formation | Plan de formation |
| **DV-3.2** | Documents d'accompagnement à la formation des superutilisateurs, en français. | ✅ Conception | ENF-25 | Documentation | Guides éditables générés du produit |
| **DV-3.3** | Aide en ligne à l'utilisation de la solution, en français, pour les utilisateurs. | ✅ Conception | ENF-26, EF-01 | frontend (aide) | Aide contextuelle par écran |
| **DV-3.4** | Soutien de type « assistance téléphonique » ou Web, offert en français, 24 h sur 24, 7 jours sur 7. | 🔶 Engagement d'entreprise | ENF-27 | Soutien | Astreinte 24/7 en français |
| **DV-3.5** | Le délai de réponse aux incidents critiques doit être de quatre (4) heures au maximum, sept (7) jours sur sept. Dans le cas d’un arrêt de service, le fournisseur doit assurer la remise en service dans un délai maximal… | 🔶 Engagement d'entreprise | ENF-27 | Soutien | Délais critiques 4 h / 12 h, mesurés par l'outil de billets |
| **DV-3.6** | Les délais de réponse et de résolution des incidents réguliers (non critiques), ainsi que le délai d’escalade, doivent être de 48 heures au maximum. | 🔶 Engagement d'entreprise | ENF-27 | Soutien | Délais réguliers 48 h |
| **DV-3.7** | Le fournisseur doit offrir un soutien en français durant les heures ouvrables (de 8 h à 17 h, du lundi au vendredi). | 🔶 Engagement d'entreprise | ENF-27 | Soutien | Heures ouvrables 8 h–17 h |
| **DV-3.8** | Le fournisseur doit fournir une personne-ressource dédiée pour l’implantation. | 🔶 Engagement d'entreprise | ENF-28 | Direction | Personne-ressource nommée |

## 4. Sécurité, conformité et confidentialité

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-4.1** | La solution doit avoir une certification TGV (Trousse globale de vérification) valide, émise par Santé Québec, et le soumissionnaire doit fournir l’attestation officielle de conformité de la version ainsi que les preu… | ⛔ Bloquant | — | Sécurité | Certification TGV et EFVP : hors délai (validation §3) |
| **DV-4.2** | Le fournisseur doit démontrer la conformité aux exigences ministérielles en matière d'infonuagique ainsi qu'à l'indication d'application IA-SI-2023-001-OP (mesures minimales de sécurité au regard des données lors de l… | ✅ Conception | ENF-09 | Sécurité | Fiche de conformité MCN et IA-SI-2023-001-OP |
| **DV-4.3** | L'authentification des utilisateurs doit se faire par l'entremise du protocole LDAPS et le service Active Directory ou en mode local (gestion interne par l'administrateur / pilote de la solution) | ✅ Conception | EF-30 | identite | LDAPS/AD et local |
| **DV-4.4** | La solution doit gérer les accès selon des profils attribués (RBAC). La révocation des accès à la solution doit être effectuée de manière centralisée et être fondée sur l'appartenance à un rôle ou à un groupe. | ✅ Conception | EF-31 | identite | RBAC, révocation par groupe |
| **DV-4.5** | Un code utilisateur et un mot de passe sont nécessaires pour ouvrir une session dans la solution. | ✅ Conception | EF-30 | identite | Code et mot de passe |
| **DV-4.6** | Authentification – Gestion et complexité des mots de passe La solution doit valider que le mot de passe : - A une longueur minimale de 8 caractères; - Comprend au moins une lettre majuscule, une lettre minuscule, un c… | ✅ Conception | EF-32 | identite | Politique de mot de passe |
| **DV-4.7** | La solution doit disposer d'un mécanisme permettant à l'utilisateur de retrouver ou de réinitialiser lui-même son mot de passe oublié. | ✅ Conception | EF-32 | identite | Réinitialisation en libre-service |
| **DV-4.8** | La solution doit permettre la journalisation des événements et des activités pertinentes, notamment les accès, les tentatives d’accès, les modifications aux données et les actions administratives, afin d’assurer la tr… | ✅ Conception | EF-34 | audit | Journal d'audit |
| **DV-4.9** | La solution doit permettre la gestion des utilisateurs à privilèges élevés : - Utilisation de comptes non privilégiés pour accéder à toute ressource ne nécessitant pas de droits d’accès privilégiés (séparation des ide… | ✅ Conception | EF-34 | audit, identite | Comptes à privilèges séparés, journaux immuables |
| **DV-4.10** | La solution est compatible avec le fait que les utilisateurs ont des accès limités par défaut à l'Internet | ✅ Conception | ENF-03 | frontend | Aucune ressource Internet exigée (CSP self) |
| **DV-4.11** | Les utilisateurs n'ont pas de droits d’administration (administrateur local). La solution ne doit pas exiger de privilèges d’administration à l'exécution. | ✅ Conception | ENF-03 | frontend | Rien à installer |
| **DV-4.12** | Le fournisseur devra faire usage du service F de la VGTI ainsi que de l’environnement sécurisé d’accès Netwrix Privilege Secure de l’établissement afin d’accéder à la solution. Aucune autre méthodologie ne sera autori… | 🔶 Engagement d'entreprise | ENF-10 | Exploitation | Accès par VGTI service F et Netwrix uniquement |
| **DV-4.13** | L’établissement met en place un programme de détection des vulnérabilités. Lorsqu’une vulnérabilité est détectée dans la solution, le fournisseur doit collaborer avec l’établissement afin de la corriger dans les délai… | 🔶 Engagement d'entreprise | ENF-11 | Sécurité | Collaboration GMVI |
| **DV-4.14** | Le fournisseur doit informer sans délai l’établissement lorsqu’une vulnérabilité importante, sévère ou critique est découverte et touche la solution. | 🔶 Engagement d'entreprise | ENF-11 | Sécurité | Avis sans délai |
| **DV-4.15** | La solution et ses composantes doivent être compatibles avec les solutions de protection des points de terminaison (EDR) en vigueur dans l’environnement technologique de l’établissement. À la date de l’appel d’offres,… | ✅ Conception | ENF-05 | Exploitation | Aucun agent client ; compatibilité EDR |
| **DV-4.16** | Si en mode Web : Solution web permettant un accès sécurisé de type HTTPS. | ✅ Conception | ENF-01 | infrastructure | HTTPS, balayage TLS |
| **DV-4.17** | Si en mode Web : La Solution doit fournir une authentification à facteurs multiples pour l’authentification de ses usagers dans le cas d’une exposition à Internet | ✅ Conception | EF-33 | identite | MFA hors réseau |
| **DV-4.18** | La solution doit être pleinement fonctionnelle sur postes Windows 11 avec Microsoft Edge et Google Chrome (versions à jour). | ✅ Conception | ENF-02 | frontend | e2e Chromium et Edge |
| **DV-4.19** | Tous les exécutables, bibliothèques (DLL), installateurs (MSI/EXE), services Windows, extensions de navigateur et composants logiciels fournis doivent être signés numériquement à l'aide d'un certificat de signature de… | ✅ Conception | ENF-04 | DevSecOps | Images signées, SBOM |
| **DV-4.20** | La solution doit être compatible avec l’environnement technologique de l’Organisme public (réseau sécurisé RSSS, postes Windows, appareils mobiles iOS/Android). | ✅ Conception | ENF-02 | frontend | Responsive, RSSS |
| **DV-4.21** | Toutes les données doivent être hébergées et traitées au Canada, en privilégiant, lorsque possible, une localisation au Québec. | ✅ Conception | ENF-06 | infrastructure | Région Canada imposée |
| **DV-4.22** | La solution doit établir une stratégie assurant l'intégrité et la cohérence des données en transit et au repos. | ✅ Conception | ENF-07 | persistance | Transactions, idempotence HL7, empreintes |
| **DV-4.23** | La solution doit avoir une stratégie de chiffrement des données au repos et en transit. | ✅ Conception | ENF-08 | infrastructure | TLS partout, chiffrement au repos |

## 5. Autres critères technologiques

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-5.1** | Les rôles et les responsabilités de chaque partie impliquée dans le déploiement et l'exploitation de la solution doivent être documentés et diffusés avant le début des travaux. | 🔶 Engagement d'entreprise | ENF-20 | Direction | RACI |
| **DV-5.2** | Le fournisseur doit pouvoir effectuer la maintenance et le soutien de la solution et ses composants logiciels, ainsi qu'offrir un support applicatif, en accord avec les rôles et responsabilités documentés. | 🔶 Engagement d'entreprise | ENF-20 | Soutien | Maintenance et soutien applicatif |
| **DV-5.3** | Le fournisseur de la solution doit présenter à l'établissement la nomenclature logicielle de la solution (SBOM). | ✅ Conception | ENF-12 | DevSecOps | SBOM CycloneDX |
| **DV-5.4** | Tous les composants logiciels de la solution doivent être d'actualité et sous support par leurs manufacturiers respectifs. | ✅ Conception | ENF-12 | DevSecOps | Dépendances à jour |
| **DV-5.5** | Les rustines de sécurité de tous les composants logiciels de la solution doivent pouvoir être installées périodiquement. | ✅ Conception | ENF-13 | DevSecOps | Reconstruction hebdomadaire |
| **DV-5.6** | Aucun composant de la solution ne doit faire l'objet d'un avis de fin de soutien, de vente ou de vie de la part de son manufacturier dans les 365 jours suivant la date de déploiement prévue dans l'établissement. | ✅ Conception | ENF-12 | DevSecOps | Porte fin de vie |
| **DV-5.7** | La solution doit être en mesure d'évoluer de concert avec le cycle de vie des plateformes technologiques qui la composent et le fournisseur doit être en mesure de procéder à une mise à niveau avant qu'une plateforme u… | ✅ Conception | ENF-12 | Architecture | Versions LTS, mise à niveau planifiée |
| **DV-5.8** | La solution doit pouvoir se rétablir sans intervention majeure après une interruption passagère du réseau ou le redémarrage inopiné ou volontaire d'un serveur. Si des actions particulières doivent être prises pour arr… | ✅ Conception | ENF-14 | integration, infrastructure | Essai de panne |
| **DV-5.9** | Les besoins de surveillance de la solution doivent être pris en charge par le fournisseur ou communiqués à l'équipe informatique qui en assurera le suivi. | ✅ Conception | ENF-15 | Exploitation | Sondes et métriques |
| **DV-5.10** | Les besoins en ressources informatiques de la solution, ainsi qu'une projection de leur croissance dans le temps en fonction du scénario d'utilisation, doivent être clairement communiqués à l'équipe informatique de l'… | ✅ Conception | ENF-16 | Architecture | Modèle de dimensionnement |
| **DV-5.11** | La solution doit offrir au moins un mode d'accès permettant une expérience utilisateur acceptable sur un réseau étendu (WAN) présentant une latence moyenne de 25 ms. | ✅ Conception | ENF-17 | frontend | Essai à 25 ms de latence |
| **DV-5.12** | Un plan de protection des données et un plan de recouvrement en cas de désastre doivent être documentés avant la mise en service de la solution. | ✅ Conception | ENF-18 | Exploitation | PRD/PCA, exercice |
| **DV-5.13** | Un schéma des flux réseau de la solution doit être disponible. Le schéma devra comporter les informations nécessaires à la configuration des pare-feu de l'établissement. | ✅ Conception | ENF-19 | Architecture | Matrice des flux |
| **DV-5.14** | Les connexions sortantes vers Internet à partir du réseau de l'établissement doivent être documentées et doivent obligatoirement utiliser le serveur proxy. | ✅ Conception | ENF-19 | Architecture | Proxy sortant configurable |

## 6. Exigences contractuelles

| Critère | Exigence du Devis | Verdict | Exigences | Module / responsable | Preuve |
|---|---|---|---|---|---|
| **DV-6.1** | Le fournisseur doit respecter la Loi sur la gouvernance et l'encadrement des renseignements personnels du secteur public (Loi 25). | 🔶 Engagement d'entreprise | ENF-21, EF-34 | Direction, sécurité | Loi 25 : EFVP, registre, incidents |
| **DV-6.2** | Le fournisseur de la solution doit transmettre à l'établissement, le cas échéant, tout document relatif à sa conformité à des normes de sécurité reconnues (p. ex. : ISO 27001, SOC 2, HIPAA, etc.). | 🔶 Engagement d'entreprise | — | Sécurité | ISO 27001 / SOC 2 si détenus |
| **DV-6.3** | La solution doit répondre aux normes de sécurité courantes pour toutes les technologies utilisées. Notamment, mais sans s’y limiter : HTTPS/SSL — TLS 1.2 au minimum. Les langages et les cadres applicatifs utilisés doi… | ✅ Conception | ENF-01 | infrastructure | TLS 1.2+, cadres à jour |
| **DV-6.4** | Le fournisseur doit maintenir un plan régulier de mises à jour de sécurité et de correction des vulnérabilités pour les composants (y compris l’application mobile), et aviser l’acquéreur immédiatement lors de la divul… | ✅ Conception | ENF-11 | DevSecOps | Correctifs critiques ≤ 30 jours |
| **DV-6.5** | Le fournisseur doit mettre en œuvre et maintenir un cycle de développement logiciel sécurisé (SSDLC) intégrant analyse de risques, tests de sécurité et gestion des vulnérabilités tout au long du cycle de vie. | ✅ Conception | ENF-22 | DevSecOps | SSDLC |
| **DV-6.6** | Le fournisseur doit fournir, avant la mise en production, la documentation décrivant les mécanismes de journalisation de la solution, notamment les événements journalisés, les informations consignées, les modalités d’… | ✅ Conception | ENF-21 | audit | Catalogue des événements journalisés |
| **DV-6.7** | À titre indicatif et sans que cela serve à l'adjudication, le soumissionnaire doit indiquer le prix unitaire de chaque licence additionnelle ainsi que les modalités de tarification applicables à l’augmentation du nomb… | 🔶 Engagement d'entreprise | — | Finances | Prix de licence additionnelle |
| **DV-6.8** | Le prix de la soumission doit inclure un plan complet de déploiement et d’accompagnement des utilisateurs, y compris la formation initiale et la mise à disposition du matériel de formation en français. | 🔶 Engagement d'entreprise | ENF-25 | Direction | Plan de déploiement et formation inclus |
| **DV-6.9** | À titre indicatif et sans que cela serve à l'adjudication, le soumissionnaire doit indiquer le prix des formations autres que la formation initiale, laquelle doit être incluse dans le prix de la soumission. Ces prix d… | 🔶 Engagement d'entreprise | — | Finances | Prix des formations additionnelles |
| **DV-6.10** | L'organisme public détient un droit d'audit annuel, réalisé par un tiers indépendant désigné par l'organisme public, sur préavis raisonnable de 30 jours. L'audit porte sur le respect par le fournisseur des engagements… | 🔶 Engagement d'entreprise | — | Direction | Droit d'audit annuel |
