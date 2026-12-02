# ADR 0054 — Notes évolutives : versions en ajout seul, signature scellée (SHA-256 + Ed25519), PDF/A-2b avec Code 128

- **Statut :** Accepté · **Date :** 2026-12-01 · **Story :** [VM-13](../stories/VM-13.md) · **Exigences :** EF-14, EF-15, EF-16
  (DV-2.13, DV-2.14, DV-2.15)

## Contexte
DV-2.14 demande une signature électronique « liant identité, contenu, date-heure et version, avec intégrité et piste d'audit ». La
question Q-08 (infrastructure à clés de l'établissement) est ouverte ; Q-06 (dépôt au dossier) aussi. DV-2.15 impose des codes à
barres « normalisés » et un contenu minimal ; l'archivage au dossier appelle un PDF durable. Le poste travaille hors ligne : seules
les bibliothèques déjà présentes (PDFBox 3.0.8, JDK 25) sont utilisables (ADR 0028).

## Options
1. **Empreinte SHA-256 seule**, conservée avec la version : détecte une altération du contenu, mais pas une altération conjointe du
   contenu et de l'empreinte par qui écrit en base.
2. **Empreinte SHA-256 scellée par une clé de la plateforme (Ed25519)** : la clé privée est hors de la base ; une altération du
   contenu ou de l'empreinte est détectée ; l'identité est celle de la session ré-authentifiée.
3. **Signature PAdES par certificat de l'établissement** : répond le mieux à Q-08, mais exige l'ICP de l'établissement (inconnue) et
   une bibliothèque de signature PDF absente hors ligne.

## Décision
**Option 2**, derrière le port `SceauNotes` : l'adaptateur Ed25519 (JDK) peut être remplacé par un adaptateur d'ICP (option 3) sans
toucher au domaine.
- **Empreinte** : SHA-256 de la forme canonique `note|version|signataire|instant ISO-8601|contenu` (UTF-8, séparateur `\n`), calculée
  dans le domaine ; **sceau** Ed25519 de l'empreinte, conservé avec l'algorithme et l'identifiant de la clé (16 premiers caractères
  hexadécimaux de l'empreinte de la clé publique), ce qui permet la rotation.
- **Ré-authentification** : la signature exige la ressaisie du mot de passe, vérifiée par la méthode de la session (compte local ou
  annuaire) au moyen du port publié `identite.application.port.VerificationIdentite` (même contrôle que l'enrôlement, ADR 0045, sans
  la règle des plages internes propre à l'enrôlement). Une session d'un fournisseur externe est refusée (`intervention.note.
  reauthentification-indisponible`) jusqu'à Q-08.
- **Versions en ajout seul** : modifier ajoute une version ; modifier après signature ajoute une version non signée (la note redevient
  un brouillon) ; la signature reste attachée à sa version. Déclencheurs refusant `UPDATE`/`DELETE` sur versions et signatures.
- **Vérification** : recalcul de l'empreinte de la version signée et contrôle du sceau ; résultat `INTACTE` (signataire, instant,
  version), `ALTEREE` ou `NON_SIGNEE`.
- **PDF** : PDF/A-2b et balisé (PDF/UA visé), Noto Sans incorporée, profil sRGB du JDK en intention de sortie, XMP écrit
  directement (`pdfaid:part 2`, `pdfaid:conformance B`, `pdfuaid:part 1`). Codes à barres **Code 128** (jeu B, ISO/IEC 15417)
  dessinés en vecteurs, sous-titrés en clair. Moteur de mise en page dans `commun/infrastructure/pdf` (ADR 0028), encodeur Code 128
  dans `commun/infrastructure/codebarre`.
- **Contenu minimal** (EF-16) : dossier = identifiant de l'usager rattaché à l'installation du séjour de l'intervention ; admission =
  numéro de visite de ce séjour ; NAM = identifiant du type que le tenant désigne dans les paramètres des notes. Nom et prénom
  imprimés en entier (colonnes de 100 caractères en base, au-delà des 30 exigés). Lus par deux ports publiés neufs
  (`patient.DonneesNotePatient`, `parcours.AdmissionsPatient`) **après** la consignation de la divulgation.

## Conséquences
- (+) Altération détectable même par qui écrit en base ; identité ré-authentifiée ; aucune dépendance nouvelle.
- (+) L'adaptateur du sceau et le dépôt au dossier (VM-13b, Q-06) se branchent sans modifier le domaine.
- (−) Le sceau n'est pas une signature PAdES lisible par un lecteur PDF : la preuve d'intégrité se vérifie par VinaMedic (route
  `verification`), et le PDF en porte la mention (signataire, instant, empreinte abrégée).
- (−) La clé privée de la plateforme devient un secret critique (rotation par identifiant de clé ; démarrage refusé sans elle hors
  local/test) ; les clés retirées restent publiées pour la vérification des notes anciennes.
- (−) veraPDF n'étant pas disponible hors ligne, la conformité PDF/A est vérifiée par assertions (métadonnées, intention de sortie,
  polices incorporées) et à la main sur échantillon avant le dépôt de la soumission.
