# Diagrammes de séquence

## S1 — Une administration d'antibiotique reçue de GespharX déclenche une alerte

```mermaid
sequenceDiagram
  autonumber
  participant G as GespharX
  participant R as Récepteur HL7 (integration)
  participant DB as PostgreSQL
  participant P as pharmacie
  participant REF as referentiel
  participant D as decision
  G->>R: RAS^O17 (MLLP/TLS), MSH-10 = id unique
  R->>DB: INSERT message_entrant (msh10 unique) — idempotence
  alt déjà reçu
    R-->>G: ACK AA (doublon ignoré)
  else nouveau
    R->>REF: résoudre code médicament GespharX → antimicrobien (correspondance en vigueur)
    alt code inconnu
      R->>DB: message en QUARANTAINE (motif nommé)
      R-->>G: ACK AE
    else connu
      R->>P: EnregistrerAdministration(usager, molécule, quantité, voie, instant)
      P->>DB: INSERT administration
      P-)D: événement AdministrationEnregistree (même transaction)
      D->>DB: règles en vigueur de l'organisme (version, paramètres)
      D->>D: évaluer chaque règle sur le contexte de l'usager
      opt constat
        D->>DB: créer ou réarmer l'alerte (clé usager × règle), priorité du catalogue
      end
      R-->>G: ACK AA
    end
  end
```

## S2 — Le pharmacien traite une alerte : intervention, note, signature

```mermaid
sequenceDiagram
  autonumber
  actor Ph as Pharmacien
  participant W as Application web
  participant S as suivi
  participant I as intervention
  participant A as audit
  participant DOC as Stockage documents
  Ph->>W: ouvrir sa liste de travail (unité)
  W->>S: GET /api/v1/listes-travail/{id}
  S-->>W: alertes priorisées, nouvelles du jour marquées
  Ph->>W: ouvrir la ligne du temps de l'usager
  W->>S: GET /api/v1/usagers/{id}/ligne-temps
  S->>A: journaliser la consultation
  S-->>W: antibiotiques, cultures, FSC, CRP, créatinine, dosages
  Ph->>W: enregistrer l'intervention (type, recommandation, résultat)
  W->>I: POST /api/v1/interventions (If-Match: version de l'alerte)
  alt alerte modifiée entre-temps
    I-->>W: 409 — nomme l'auteur de la version courante
  else
    I-->>W: 201 intervention, alerte close
  end
  Ph->>W: générer la note du modèle « Désescalade »
  W->>I: POST /api/v1/interventions/{id}/notes {modele}
  I-->>W: brouillon prérempli (identifiants, codes à barres)
  Ph->>W: modifier, puis signer (ré-authentification)
  W->>I: POST /api/v1/notes/{id}/signature
  I->>I: empreinte SHA-256 du contenu + identité + instant + version
  I->>DOC: PDF/A avec codes à barres Code 128
  I->>A: journaliser la signature
  I-->>W: note signée (PDF), prête au dépôt
```

## S3 — Calcul des DDD / DOT / LOT pour un rapport

```mermaid
sequenceDiagram
  autonumber
  actor U as Utilisateur
  participant RP as rapport
  participant C as consommation
  participant PH as pharmacie (port)
  participant PA as parcours (port)
  participant REF as referentiel (port)
  U->>RP: exécuter « Consommation par unité, T3 2026, classe J01D »
  RP->>C: calculer(période, unités, classes ATC)
  C->>PH: administrations agrégées par jour × molécule × voie
  C->>REF: DDD de référence en vigueur à chaque date
  C->>PA: jours-présence par unité et période
  C-->>RP: DDD, DOT, LOT pour 1 000 jours-présence
  RP-->>U: tableau, graphique, export XLSX / PDF
```

## S4 — Connexion LDAPS avec MFA hors réseau

```mermaid
sequenceDiagram
  autonumber
  actor U as Utilisateur
  participant W as Application web
  participant ID as identite
  participant AD as Active Directory
  U->>W: identifiant + mot de passe
  W->>ID: POST /api/v1/sessions
  ID->>AD: bind LDAPS (636), groupes de l'utilisateur
  AD-->>ID: succès, groupes
  ID->>ID: rôles de l'organisme associés aux groupes, révocation = groupe retiré
  alt hors réseau de l'établissement
    ID-->>W: second facteur requis
    U->>W: code TOTP
    W->>ID: POST /api/v1/sessions/second-facteur
  end
  ID-->>W: jeton de session (permissions résolues à chaque requête)
```
