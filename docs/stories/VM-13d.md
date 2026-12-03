# VM-13d — Signature des notes par le certificat de l'établissement

Exigence : **EF-15** (DV-2.14 : « fonction de signature électronique liant identité, contenu, date-heure et version, avec intégrité et
piste d'audit »). Module : `intervention`, client. Analyse : [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md)
(R-8 à R-10) ; décision : [ADR 0061](../adr/0061-signature-par-certificat-de-l-etablissement.md). Bâtie **sans réponse à Q-08** : le
tenant choisit qui scelle ses notes ; la signature personnelle par carte à puce n'est pas retenue (composant installé sur les postes).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Le tenant choisit `PLATEFORME` (défaut) ou `ETABLISSEMENT` ; une stratégie inconnue est refusée sur son champ `strategieSignature` ; `ETABLISSEMENT` sans certificat déclaré est refusé (409 `intervention.note.certificat-invalide`) ; NAM et dépôt conservent la stratégie ; journalisé comme configuration ; réservé à `intervention.modele.administrer` | `SignatureNotesGestionnaireTest`, `SignatureEtablissementControllerTest`, BDD 10, Vitest, e2e `vm13d-signature` |
| CA-2 | Sous `ETABLISSEMENT`, la ressaisie du mot de passe reste exigée (R-8) ; l'empreinte SHA-256 de la forme canonique est signée par la clé du certificat courant (SHA256withRSA ou SHA256withECDSA), identifiée par l'empreinte du certificat ; certificat expiré ou pas encore valide à l'instant de signer : 409, aucune signature partielle (R-9) | `CachetEtablissementTest`, `SignatureEtablissementControllerTest` |
| CA-3 | Une note se vérifie sous la stratégie de **sa** signature, même après un changement de stratégie ou une rotation du certificat (certificat retiré déclaré) ; une altération est détectée (R-10) | `CachetEtablissementTest`, `SignatureParStrategieTest` |
| CA-4 | Le PDF d'une version signée sous `ETABLISSEMENT` porte une signature PAdES B-B (CMS détaché `ETSI.CAdES.detached`, `signingCertificateV2`, chaîne incluse), ajoutée par enregistrement incrémental, vérifiable par le certificat ; sans cette stratégie ou sans certificat valide à l'impression, le PDF est rendu tel quel | `SignatureParStrategieTest`, `SignatureEtablissementControllerTest` |
| CA-5 | Le certificat déclaré est décrit (titulaire, émetteur, validité, empreinte), jamais sa clé ; un magasin illisible arrête le démarrage | `CachetEtablissementTest`, `PageModelesNotes.test.tsx` |
| CA-6 | La section « Signature des notes » de l'écran des modèles choisit la stratégie, décrit le certificat ou dit qu'aucun n'est déclaré ; axe-core à 0 dans chaque état | `PageModelesNotes.test.tsx`, e2e `vm13d-signature` |

## 2. Conception

Voir l'ADR 0061. Port `ScellementNotes(locataire, forme)` aiguillé par `ScellementParStrategieAdaptateur` (signature : stratégie
courante ; vérification : algorithme du scellé) ; `ScellementCertificatAdaptateur` et `MagasinCertificats` (coffre
`VINAMEDIC_NOTES_CERTIFICATS` : JSON {tenant: {pkcs12, motDePasse, retires[]}}, lu une fois au démarrage) ; port `CachetPdf`
(`CachetPdfAdaptateur`, PDFBox + BouncyCastle) appliqué par `AssemblageNotePdf` à l'impression comme au dépôt ; port
`CertificatsEtablissement` pour la lecture des paramètres. Colonne `parametres_notes.strategie_signature` ; `sceau` élargi à 700.

- **OWASP** : A01 refus par défaut ; A02 clé jamais exposée (`toString` masqué, aucune clé dans une réponse), algorithmes SHA-256 ;
  A05 magasin illisible = démarrage refusé ; A08 vérification par le certificat déclaré de l'identifiant, jamais par un certificat
  fourni avec la note.
- **Écart nommé** : la révocation (OCSP/LCR) n'est pas consultée par la plateforme (ADR 0061) ; horodatage par une autorité (PAdES
  B-T) non fourni : l'heure de signature est celle de la plateforme.

## 3. Essais

Application (`SignatureNotesGestionnaireTest`, 5), infrastructure (`CachetEtablissementTest` 13, `SignatureParStrategieTest` 6 —
certificats RSA et EC générés par le keytool du JDK, jamais versionnés), API sur PostgreSQL (`SignatureEtablissementControllerTest`,
4, certificat déclaré au coffre du contexte), BDD `10-notes-evolutives.md` (+3, suite 288/288), Vitest + axe (écran, passerelle),
e2e `vm13d-signature` (écrite, compilée ; jouée à la vérification de fin de série).
