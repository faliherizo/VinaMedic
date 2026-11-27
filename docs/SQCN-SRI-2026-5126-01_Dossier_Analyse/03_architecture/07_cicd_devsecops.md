# CI/CD et DevSecOps

Le pipeline transpose celui des produits VINA en production (urgences-sante : `.github/workflows/`), adapté à la pile de
VinaMedic. Il répond à DV-4.19 (signature), DV-5.3 à 5.6 (SBOM, composants à jour, rustines, fin de vie), DV-6.4 (correctifs
critiques ≤ 30 jours) et DV-6.5 (SSDLC).

## 1. Chaîne

```mermaid
flowchart LR
  subgraph PR["Demande de fusion"]
    S[Secrets<br/>gitleaks + Trivy fs] --> B
    SA[SAST<br/>Semgrep] --> B
    DEP[Dépendances<br/>Trivy, npm audit, OWASP DC] --> B
    IAC[IaC<br/>Trivy config, tflint] --> B
    B[Construire et tester<br/>mvn verify · vitest · tsc] --> Q{Portes de qualité}
  end
  Q -- couverture ≥ 96 %, ArchUnit, mutation, a11y --> IMG[Images<br/>Trivy image, SBOM CycloneDX, cosign]
  IMG --> E2E[Pile éphémère<br/>e2e Playwright + axe-core<br/>intrusion + ZAP]
  E2E --> R[Recette<br/>déploiement automatique]
  R --> TLS[Balayage TLS<br/>testssl.sh]
  R --> PERF[Performance<br/>JMeter, latence 25 ms]
  R -- approbation manuelle --> PROD[Production]
  PROD --> REP[Exercice de reprise<br/>trimestriel]
  CRON[Hebdomadaire] -. reconstruire, re-scanner .-> IMG
```

## 2. Portes (bloquantes)

| Porte | Outil | Seuil |
|---|---|---|
| Secrets dans l'historique et l'arborescence | gitleaks, Trivy | 0 |
| Analyse statique | Semgrep (règles Java, TypeScript, OWASP) | 0 constat de sévérité élevée |
| Vulnérabilités des dépendances | Trivy, npm audit, OWASP Dependency-Check | 0 HIGH/CRITICAL corrigeable |
| Fin de vie des composants | endoflife.date (script) | Aucun composant en fin de vie dans les 365 jours |
| Infrastructure | Trivy config, `terraform validate`, `terraform test` | 0 HIGH/CRITICAL |
| Images | Trivy image ; **cosign** (signature) ; **SBOM CycloneDX** publié | 0 HIGH/CRITICAL ; signature vérifiée au déploiement |
| Tests serveur | `mvn verify` : JUnit, Testcontainers PostgreSQL, ArchUnit, JaCoCo | Couverture ≥ 96 % globale **et par classe** ; règles d'architecture : 0 violation |
| Mutation | PIT | MSI ≥ 80 % (≥ 90 % sur le domaine) |
| Tests interface | `tsc --noEmit`, vitest | 100 % des essais ; couverture ≥ 96 % |
| Accessibilité | axe-core sur chaque écran et état, 4 largeurs | 0 violation |
| e2e | Playwright contre la pile éphémère | 100 % |
| Intrusion | Suite assertive (refus par défaut, isolation, injection SQL, XSS, SSRF…) + ZAP | 0 échec |

## 3. Gestion des vulnérabilités (DV-4.13, 4.14, 6.4)

| Sévérité | Délai de correctif en production | Avis à l'établissement |
|---|---|---|
| Critique | ≤ 7 jours (contrat : ≤ 30 jours) | Sans délai |
| Élevée | ≤ 30 jours | Sans délai |
| Moyenne | ≤ 90 jours | Bilan mensuel |
| Faible | Prochaine version | Bilan mensuel |

Les images sont reconstruites chaque semaine sur les images de base corrigées (DV-5.5) ; un constat nouveau sur une version en
production ouvre automatiquement un billet et avise le responsable de la sécurité.

## 4. SSDLC (DV-6.5)

| Étape | Pratique |
|---|---|
| Récit | Analyse de risque (STRIDE) et critères de sécurité dans le récit |
| Conception | ADR ; revue des flux et des données sensibles (EFVP) |
| Code | Normes, revue par un pair, portes automatiques ci-dessus |
| Essai | Tests de sécurité automatisés, tests d'intrusion à chaque version majeure |
| Livraison | Images signées, SBOM, notes de version |
| Exploitation | Correctifs planifiés, surveillance, exercices de reprise |
