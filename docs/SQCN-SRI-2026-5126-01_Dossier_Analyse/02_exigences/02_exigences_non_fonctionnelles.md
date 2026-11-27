# Exigences non fonctionnelles — sécurité, technologie, exploitation, soutien

| ID | Exigence | Source | Réponse de conception | Vérification |
|---|---|---|---|---|
| **ENF-01** | Solution web en HTTPS, TLS 1.2 minimum | DV-4.16, 6.3 | TLS 1.2/1.3 au répartiteur, HSTS ; aucun port en clair | Balayage TLS en CI (testssl.sh) |
| **ENF-02** | Fonctionne sur Windows 11 avec Edge et Chrome à jour ; environnement RSSS, iOS/Android | DV-4.18, 4.20 | Application web responsive, sans plugin ni client lourd | e2e Playwright Chromium + Edge ; audit géométrique 4 largeurs |
| **ENF-03** | Aucun privilège administrateur à l'exécution ; postes sans droits admin ; accès Internet limité | DV-4.10, 4.11 | Rien à installer sur le poste ; aucune ressource externe chargée par le navigateur (CSP `self`) | Essai CSP ; e2e hors ligne de CDN |
| **ENF-04** | Composants signés (MSI, EXE, DLL, extensions) | DV-4.19 | Sans objet pour le poste (rien d'installé) ; images de conteneur signées (cosign) et SBOM | Pipeline : signature et vérification |
| **ENF-05** | Compatible EDR (Defender for Endpoint/Server, Trend Micro Vision One) | DV-4.15 | Aucun agent sur le poste ; serveurs Linux standards, sans exclusion d'EDR exigée | Documentation d'exploitation |
| **ENF-06** | Données hébergées et traitées au Canada, de préférence au Québec | DV-4.21 | Région Canada-Centre (Montréal) ; copies au Québec ; aucun service hors Canada | Terraform : région imposée et vérifiée |
| **ENF-07** | Intégrité et cohérence des données en transit et au repos | DV-4.22 | Transactions ACID PostgreSQL ; messages HL7 idempotents (clé MSH-10) ; empreintes des notes signées | Essais d'intégration Testcontainers |
| **ENF-08** | Chiffrement au repos et en transit | DV-4.23 | TLS partout (y compris vers la base, `sslmode=verify-full`) ; volumes et sauvegardes chiffrés (KMS) | Terraform ; essai de connexion refusée en clair |
| **ENF-09** | Conformité infonuagique ministérielle et IA-SI-2023-001-OP | DV-4.2 | Fiche de conformité par mesure ; hébergeur qualifié MCN | Dossier de sécurité |
| **ENF-10** | Accès du fournisseur par le service F de la VGTI et Netwrix Privilege Secure uniquement | DV-4.12 | Aucun accès d'exploitation en dehors de ces canaux ; pas de bastion propre | Procédure d'exploitation |
| **ENF-11** | Programme de gestion des vulnérabilités : collaboration, avis sans délai, correctifs critiques ≤ 30 jours | DV-4.13, 4.14, 6.4 | Analyse continue (Trivy, dépendances, SAST) ; avis automatique au responsable de sécurité | DevSecOps — [07_cicd_devsecops.md](../03_architecture/07_cicd_devsecops.md) |
| **ENF-12** | SBOM ; composants à jour, sous support, sans fin de vie dans les 365 jours | DV-5.3, 5.4, 5.6, 5.7 | SBOM CycloneDX par version ; porte « fin de vie » sur les dépendances | Pipeline |
| **ENF-13** | Rustines de sécurité installables périodiquement | DV-5.5 | Images reconstruites chaque semaine ; déploiement sans arrêt | Pipeline planifié |
| **ENF-14** | Reprise sans intervention après coupure réseau ou redémarrage | DV-5.8 | Reconnexion automatique (pool), file d'entrée HL7 persistante et rejouable, démarrage idempotent | Essai de panne (redémarrage du serveur sous charge) |
| **ENF-15** | Surveillance prise en charge ou communiquée | DV-5.9 | Sondes santé et métriques (Actuator, Prometheus) ; alertes | Tableau de bord d'exploitation |
| **ENF-16** | Besoins en ressources et projection de croissance communiqués | DV-5.10 | Modèle de dimensionnement par lits et messages/jour | [06_deploiement.md](../03_architecture/06_deploiement.md) |
| **ENF-17** | Expérience acceptable sur un WAN à 25 ms de latence | DV-5.11 | Écrans en une à trois requêtes, compression, cache des référentiels | Essai de performance avec latence injectée (25 ms) |
| **ENF-18** | Plan de protection des données et plan de reprise documentés avant la mise en service | DV-5.12 | PRD/PCA, RPO 15 min, RTO 4 h, exercices | Exercice de reprise journalisé |
| **ENF-19** | Schéma des flux réseau pour les pare-feu ; sorties Internet documentées, par le proxy | DV-5.13, 5.14 | Matrice des flux (source, destination, port, protocole) ; aucun appel sortant non déclaré ; proxy configurable | [06_deploiement.md](../03_architecture/06_deploiement.md) §3 |
| **ENF-20** | Rôles et responsabilités de déploiement et d'exploitation documentés | DV-5.1, 5.2 | Matrice RACI | [04_roadmap/01_roadmap.md](../04_roadmap/01_roadmap.md) |
| **ENF-21** | Journalisation documentée : événements, informations, accès, conservation | DV-6.6 | Catalogue des événements journalisés et de leur rétention | `audit` |
| **ENF-22** | Cycle de développement sécurisé (SSDLC) | DV-6.5 | Analyse de risque par récit, tests de sécurité en CI, tests d'intrusion | DevSecOps |
| **ENF-23** | Accessibilité | — (obligation du réseau, SGQRI 008 3.0) | WCAG 2.2 AA | axe-core en e2e |
| **ENF-24** | Performance | — (attente du métier) | p95 ≤ 2 s pour les transactions courantes ; ligne du temps ≤ 1 s | JMeter |

## Soutien, formation, implantation (engagements d'entreprise)

| ID | Exigence | Source | Engagement à prendre |
|---|---|---|---|
| **ENF-25** | Formation des superutilisateurs en français, documents d'accompagnement | DV-3.1, 3.2, 6.8 | Plan de formation et guides éditables |
| **ENF-26** | Aide en ligne en français | DV-3.3 | Aide contextuelle par écran (dans le produit) |
| **ENF-27** | Soutien 24/7 en français ; incident critique : réponse ≤ 4 h, remise en service ≤ 12 h ; régulier : 48 h ; heures ouvrables 8 h–17 h | DV-3.4 à 3.7 | Dotation et astreinte ; l'outil de billets mesure les délais |
| **ENF-28** | Personne-ressource dédiée à l'implantation | DV-3.8 | Nommée dans la soumission |
