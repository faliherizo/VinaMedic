# Déploiement, flux réseau et dimensionnement

## 1. Diagramme de déploiement (cible infonuagique, région Canada)

```mermaid
flowchart TB
  subgraph Etab["Réseau de l'établissement (RSSS)"]
    P[Postes Windows 11<br/>Edge / Chrome]
    PX[Proxy sortant]
    MI[Moteur d'interface<br/>ou systèmes sources]
    AD[(Active Directory<br/>LDAPS)]
  end
  subgraph Canada["Hébergement — région Canada (Montréal), qualifié MCN"]
    WAF[Répartiteur HTTPS + WAF<br/>TLS 1.2/1.3]
    subgraph Grappe["Grappe de conteneurs (2 zones)"]
      WEB[web — nginx + React<br/>×2]
      API[api — Spring Boot<br/>×2]
      HL7[hl7 — récepteur MLLP/TLS<br/>×2]
    end
    DB[(PostgreSQL 17 géré<br/>Multi-AZ, chiffré, RLS)]
    OBJ[(Stockage d'objets chiffré<br/>PDF signés, exports)]
    SAV[(Coffre de sauvegardes<br/>PITR, copies au Québec)]
    MON[Surveillance<br/>métriques, journaux, alertes]
  end
  P -- HTTPS 443 --> PX --> WAF --> WEB --> API
  MI -- MLLP/TLS 6661 ou HTTPS 443 --> HL7
  HL7 --> DB
  API --> DB
  API --> OBJ
  API -- LDAPS 636 via tunnel IPsec --> AD
  DB --> SAV
  API --> MON
  HL7 --> MON
```

Variante **sur site** (D-03) : mêmes conteneurs sur la plateforme de conteneurs de l'établissement, PostgreSQL de l'établissement,
pas de tunnel. Le livrable est le même : images signées, manifestes, SBOM.

## 2. Environnements

| Environnement | Rôle | Données |
|---|---|---|
| Développement | Poste du développeur (`docker compose`) | Synthétiques |
| Intégration (CI) | Pile éphémère par demande de fusion : e2e, intrusion, performance de fumée | Synthétiques |
| Recette | Validation par l'établissement, messages HL7 d'essai des systèmes sources | Anonymisées |
| Production | Région Canada | Réelles, chiffrées |

## 3. Matrice des flux réseau (pare-feu de l'établissement, DV-5.13, 5.14)

| # | Source | Destination | Port / protocole | Sens | Objet |
|---|---|---|---|---|---|
| F1 | Postes | Répartiteur VinaMedic | 443 / HTTPS, via le proxy | Sortant | Application web |
| F2 | Systèmes sources ou moteur d'interface | Récepteur HL7 | 6661 / MLLP sur TLS, ou 443 / HTTPS | Sortant | Messages ADT, RDE/RAS, ORU |
| F3 | API VinaMedic | Active Directory | 636 / LDAPS, dans le tunnel IPsec | Entrant (tunnel) | Authentification, groupes |
| F4 | API VinaMedic | Dépôt au dossier de l'usager | Selon D-01 | Entrant (tunnel) | Notes signées |
| F5 | Accès d'exploitation du fournisseur | Ressources de l'établissement | VGTI service F, Netwrix Privilege Secure | — | DV-4.12 ; aucun autre canal |

Aucun autre flux. Aucune ressource tierce n'est chargée par le navigateur (CSP `self`) : un poste sans accès Internet général
fonctionne, seul F1 doit être autorisé.

## 4. Dimensionnement (DV-5.10) — hypothèses à confirmer (Q-03)

| Paramètre | Hypothèse Côte-Nord | Effet |
|---|---|---|
| Lits de soins aigus | ≈ 400 | ≈ 146 000 jours-présence / an |
| Utilisateurs nommés | ≈ 40 (pharmaciens, microbiologistes, PCI, gestion) ; ≈ 15 simultanés | 2 instances d'API suffisent, la seconde pour la haute disponibilité |
| Messages HL7 / jour | ≈ 20 000 (administrations ≈ 15 000, ADT ≈ 2 000, laboratoire ≈ 3 000) | ≈ 1 message / 4 s en moyenne, pointes × 10 |
| Croissance des données | ≈ 6 Go / an (administrations et résultats), documents ≈ 2 Go / an | Base 50 Go sur 3 ans, avec marge |

| Composant | Instances | vCPU | Mémoire |
|---|---:|---:|---:|
| api | 2 | 2 | 4 Gio |
| hl7 | 2 | 1 | 2 Gio |
| web | 2 | 0,25 | 256 Mio |
| PostgreSQL | 1 + réplique synchrone | 2 | 8 Gio |

## 5. Disponibilité et reprise

| Objectif | Valeur | Moyen |
|---|---|---|
| Disponibilité | 99,5 % (à convenir) | Deux zones, deux instances, bascule de la base automatique |
| RPO | 15 minutes | Restauration à un instant donné (journaux de transactions) |
| RTO | 4 heures (incident critique : remise en service ≤ 12 h, DV-3.5) | Infrastructure codifiée, images reconstruites, exercice trimestriel |
| Messages HL7 pendant une panne | Aucun perdu | Les systèmes sources rejouent sans ACK ; l'idempotence MSH-10 absorbe les doublons |
