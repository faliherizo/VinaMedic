# Modèle conceptuel de données (MCD)

Toute table porte `organisme_id` (isolation RLS) ; les tables de référentiels portent une **période d'effet** et une **version**.
Les identifiants de l'usager (NAM, no de dossier) sont **chiffrés**, recherchés par **empreinte**.

## 1. Données cliniques reçues

```mermaid
erDiagram
  ORGANISME ||--o{ INSTALLATION : regroupe
  INSTALLATION ||--o{ UNITE : contient
  ORGANISME ||--o{ USAGER : "a pour usagers"
  USAGER ||--o{ IDENTIFIANT_USAGER : "porte (NAM, dossier — chiffrés)"
  USAGER ||--o{ SEJOUR : "est admis"
  SEJOUR ||--o{ MOUVEMENT : "admission, transfert, sortie"
  MOUVEMENT }o--|| UNITE : "dans"
  MOUVEMENT }o--o| MEDECIN : "médecin traitant"
  SEJOUR ||--o{ ORDONNANCE : "prescrit (GespharX)"
  ORDONNANCE }o--|| ANTIMICROBIEN : "molécule"
  ORDONNANCE ||--o{ ADMINISTRATION : "dose administrée"
  USAGER ||--o{ RESULTAT_LABO : "hémato, biochimie, dosages"
  RESULTAT_LABO }o--|| ANALYSE : "code (catalogue)"
  USAGER ||--o{ CULTURE : "prélèvement"
  CULTURE ||--o{ ISOLAT : "organisme isolé"
  ISOLAT }o--|| MICROORGANISME : "identifié"
  ISOLAT ||--o{ SENSIBILITE : "S / I / R"
  SENSIBILITE }o--|| ANTIMICROBIEN : "testé"
  MESSAGE_ENTRANT }o--|| CONNECTEUR : "reçu par"

  USAGER {
    uuid id
    date naissance
    string sexe
  }
  SEJOUR {
    uuid id
    string no_admission_chiffre
    timestamp admission
    timestamp sortie
    string motif
  }
  MOUVEMENT {
    uuid id
    timestamp debut
    timestamp fin
    string type
  }
  ORDONNANCE {
    uuid id
    date debut
    date fin
    string voie
    string frequence
    decimal dose
    string unite
  }
  ADMINISTRATION {
    uuid id
    timestamp administree_le
    decimal quantite
    string voie
  }
  RESULTAT_LABO {
    uuid id
    timestamp preleve_le
    decimal valeur
    string unite
    string statut "PRELIMINAIRE|FINAL|CORRIGE"
  }
  CULTURE {
    uuid id
    string site
    timestamp preleve_le
    string statut
  }
  SENSIBILITE {
    string interpretation "S|I|R"
    decimal cmi
  }
  MESSAGE_ENTRANT {
    uuid id
    string msh10
    string type
    string etat "RECU|TRAITE|QUARANTAINE"
  }
```

## 2. Antibiogouvernance

```mermaid
erDiagram
  REGLE_DECISION ||--o{ VERSION_REGLE : "versionnée"
  VERSION_REGLE ||--o{ ALERTE : "déclenche"
  USAGER ||--o{ ALERTE : "concerne"
  ALERTE }o--|| PRIORITE : "catalogue"
  ALERTE ||--o{ HISTORIQUE_ALERTE : "nouvelle, vue, reportée, close"
  LISTE_TRAVAIL ||--o{ ENTREE_LISTE : contient
  ENTREE_LISTE }o--|| USAGER : vise
  SUIVI_USAGER }o--|| USAGER : "suit"
  SUIVI_USAGER }o--|| UTILISATEUR : "responsable (transférable)"
  ALERTE ||--o| INTERVENTION : "traitée par"
  INTERVENTION }o--|| TYPE_INTERVENTION : "catalogue"
  INTERVENTION }o--|| RESULTAT_INTERVENTION : "acceptée, refusée, sans réponse"
  INTERVENTION ||--o{ NOTE_EVOLUTIVE : "consignée"
  NOTE_EVOLUTIVE }o--|| MODELE_NOTE : "générée de"
  NOTE_EVOLUTIVE ||--o{ VERSION_NOTE : "versions"
  VERSION_NOTE ||--o| SIGNATURE : "signée"
  NOTE_EVOLUTIVE }o--|| TYPE_DOCUMENT : "code + code à barres"

  VERSION_REGLE {
    int version
    string type_critere
    jsonb parametres
    date effet_debut
    date effet_fin
  }
  ALERTE {
    uuid id
    string etat
    date reportee_au
    timestamp creee_le
    bigint version
  }
  INTERVENTION {
    uuid id
    timestamp le
    string recommandation
    string suivi
  }
  VERSION_NOTE {
    int no
    text contenu
    string empreinte_sha256
  }
  SIGNATURE {
    uuid signataire
    timestamp signe_le
    string empreinte
    string algorithme
  }
```

## 3. Référentiels dynamiques (aucune liste figée)

```mermaid
erDiagram
  CATALOGUE ||--o{ VALEUR_CATALOGUE : "valeurs datées"
  CATALOGUE ||--o{ CORRESPONDANCE : "code source → valeur"
  ANTIMICROBIEN }o--|| CLASSE_ATC : "classe"
  ANTIMICROBIEN ||--o{ DDD_REFERENCE : "DDD OMS par voie, datée"
  ANTIMICROBIEN }o--o{ SURVEILLANCE_ATB : "sous surveillance"
  MICROORGANISME }o--|| CATALOGUE : "abréviation locale"

  CATALOGUE {
    uuid id
    string code "PRECAUTION, PRIORITE, TYPE_INTERVENTION, …"
  }
  VALEUR_CATALOGUE {
    string code
    string libelle_fr
    string abreviation
    date effet_debut
    date effet_fin
    bool actif
  }
  CORRESPONDANCE {
    string systeme_source
    string code_source
    date effet_debut
  }
  ANTIMICROBIEN {
    string code_atc
    string libelle_fr
    string abreviation
  }
  DDD_REFERENCE {
    string voie
    decimal ddd
    string unite
    date effet_debut
  }
```

## 4. Socle (repris de la plateforme PCI)

Organismes (`locataire`), utilisateurs, rôles, attributions et portées (`identite`), journaux d'audit chaînés (`audit`),
paramètres et tableaux de bord (`configuration`), règles de conservation (`retention`), exports et destructions
(`portabilite`), incidents de sécurité (`incident`). Leur modèle est celui de la plateforme PCI, transposé :
`docs/architecture/` du dépôt.

## 5. Calculs dérivés (projections, non stockés comme vérité)

| Calcul | Formule | Sources |
|---|---|---|
| DDD / 1 000 jours-présence | Σ (quantité administrée ÷ DDD de référence en vigueur pour la molécule et la voie) × 1 000 ÷ jours-présence | ADMINISTRATION, DDD_REFERENCE, MOUVEMENT |
| DOT / 1 000 jours-présence | Σ (jours distincts × molécule administrée) × 1 000 ÷ jours-présence | ADMINISTRATION |
| LOT / 1 000 jours-présence | Σ (jours distincts avec ≥ 1 antimicrobien) × 1 000 ÷ jours-présence | ADMINISTRATION |
| Antibiogramme cumulé | % S par (microorganisme × antimicrobien), premier isolat par usager et période, n ≥ seuil configurable | ISOLAT, SENSIBILITE |
