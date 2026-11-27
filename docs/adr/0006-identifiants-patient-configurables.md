# ADR 0006 — Identifiants patient configurables, chiffrés, recherchables par empreinte

- **Statut :** Accepté · **Date :** 2026-11-09

## Contexte
Le rapprochement régional d'un patient repose sur des identifiants hétérogènes : numéro de dossier propre à chaque installation
(ADT Clinibase, SICHELD), NAM, et — demandé en ajustement — le **NAS**. Le Contrat (10.15.03 a) impose la nécessité et la forme non
identifiante quand c'est possible ; la LRSSS classe ces identifiants comme renseignements de santé.

## Options
1. Colonnes fixes `nam`, `nas`, `numero_dossier` dans `patient` : rejeté — figé, ne couvre pas un identifiant par installation,
   impose la collecte du NAS à tous les tenants.
2. Valeurs en clair dans une table d'identifiants : rejeté — exposition en cas de fuite, d'export ou d'accès de support.
3. **Types d'identifiant administrés par le tenant + valeurs chiffrées + empreinte de recherche + masquage + démasquage audité.**

## Décision
Option 3.
- `TypeIdentifiant` (module `referentiel`) : code, libellés, portée (`LOCATAIRE`/`INSTALLATION`), **algorithme de validation**
  (`AUCUNE`, `MOTIF`, `LUHN` — stratégies du code), sensibilité (`FAIBLE`, `MODEREE`, `ELEVEE`), caractères visibles (0–4), unicité,
  motif de démasquage exigé, actif. Un type `ELEVEE` est **créé inactif** et ne s'active qu'avec une **justification**.
- `IdentifiantPatient` (module `patient`) : valeur **normalisée**, **chiffrée AES-256-GCM** (clé du tenant dérivée par HKDF d'une clé
  maîtresse hors base ; données associées = tenant + type), **empreinte HMAC-SHA-256** (clé distincte) pour la recherche exacte et
  l'unicité, longueur et suffixe visible pour l'affichage masqué.
- L'API ne rend que le masque. Le **démasquage** est une opération distincte : permission `patient.identifiant.demasquer`, motif si le
  type l'exige, événement `IdentifiantDemasque` consigné par le module `audit` **avant** de rendre la valeur (`Cache-Control: no-store`).
- Le NAS est un type parmi d'autres, livré **inactif** dans le gabarit d'amorçage, activable par l'organisme si sa politique l'exige.

## Conséquences
- (+) Aucun identifiant figé ; un tenant ajoute un identifiant sans déploiement ; minimisation par défaut.
- (+) Une fuite de la base sans la clé maîtresse ne révèle aucune valeur ; l'unicité reste garantie par index sur l'empreinte.
- (−) Pas de recherche partielle sur un identifiant (seulement exacte) — acceptable : la recherche partielle se fait par nom.
- (−) Rotation de clé = ré-chiffrement par tâche planifiée ; clé maîtresse dédiée par tenant pour l'effacement cryptographique.
- La recherche passe par `POST /api/v1/patients/recherches` : une valeur d'identifiant ne figure jamais dans une URL (journaux d'accès).
