# Intégrations HL7 (DV-2.20, 2.21)

## 1. Interfaces au Bordereau

| Système | Établissement | Messages attendus (HL7 v2) | Données | Module cible |
|---|---|---|---|---|
| **GespharX** | Pharmacie | RDE^O11 (ordonnance), RAS^O17 (administration), RDS^O13 (distribution, si pas d'administration) | Molécule, dose, voie, fréquence, début, fin, administrée le | `pharmacie` |
| **SIL Provincial Softmic** | Laboratoire de microbiologie | ORU^R01 (OBR/OBX) : cultures préliminaires et finales, isolats, antibiogrammes ; hématologie et biochimie | Organisme, S/I/R, CMI ; FSC, CRP, créatinine, dosages | `microbiologie`, `laboratoire` |
| **eClinibase** | ADT | ADT^A01, A02, A03, A04, A08, A11, A12, A13, A40 | Admission, transfert, sortie, annulations, fusion | `parcours`, `patient` |
| **Med-Urge** | Urgences Baie-Comeau, Sept-Îles | ADT^A04, A08, A03 | Séjours à l'urgence | `parcours` |
| **Stat-Urgence** | Urgences des autres sites | ADT^A04, A08, A03 | Séjours à l'urgence | `parcours` |

Versions exactes, segments Z, codes locaux et moteur d'interface en amont : **à obtenir** (Q-04). Le connecteur de chaque
système est **paramétré** (correspondances de codes, segments lus, fuseau), pas codé.

## 2. Réception

| Aspect | Règle |
|---|---|
| Transport | MLLP sur TLS (port dédié) ou HTTPS ; authentification mutuelle par certificat |
| Accusé | ACK AA après **persistance** du message ; AE si rejet fonctionnel ; AR si illisible |
| Idempotence | MSH-10 unique par connecteur : un doublon est acquitté sans retraitement |
| Ordre | Par usager, les messages se traitent dans l'ordre de réception ; un A08 antérieur n'écrase pas un état plus récent |
| Quarantaine | Code inconnu, usager non rapproché, segment obligatoire absent : le message reste lisible, motif nommé, rejouable après correction |
| Rejeu | Par l'écran d'administration, journalisé ; utile après l'ajout d'une correspondance |
| Analyseur | Interne, sans bibliothèque tierce (repris de la plateforme PCI) ; échappements HL7 et encodage gérés |
| Reprise | Après une coupure, les systèmes sources rejouent les messages non acquittés (DV-5.8) |

## 3. Rapprochement de l'usager

Par **no de dossier** de l'installation, puis NAM ; empreinte (HMAC) des identifiants chiffrés. Une fusion (A40) rattache
l'historique au dossier survivant, sans perte. Un usager non rapproché met le message en quarantaine — jamais de création
silencieuse de doublon.

## 4. Sortie : dépôt des notes (D-01)

Option privilégiée : **MDM^T02** (document avec PDF encodé en base64, OBX type ED) vers le moteur d'interface de
l'établissement, avec no de dossier, no d'admission et code de type de document (EF-16). Alternatives : dépôt de fichier PDF
avec métadonnées, ou numérisation. À trancher avec l'établissement (Q-06).
