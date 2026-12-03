# VM-13e — Signature des notes par VinaSign (empreinte cachetée et horodatée)

Exigence : **EF-15** (DV-2.14 : « fonction de signature électronique liant identité, contenu, date-heure et version, avec intégrité et
piste d'audit »). Module : `intervention`, client. Analyse : [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md)
(R-11 à R-13) ; décision : [ADR 0062](../adr/0062-signature-des-notes-par-vinasign.md). Bâtie **sans réponse à Q-08** : troisième
stratégie au choix du tenant, servie par la plateforme de signature de Vina IT Solution (`~/project/VinaSign`, mode empreinte,
VS-ADR-005).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | Le tenant choisit `VINASIGN` ; sans application VinaSign déclarée pour lui : 409 `intervention.signature.vinasign-non-configure` ; `PLATEFORME` et `ETABLISSEMENT` inchangés ; journalisé comme configuration ; réservé à `intervention.modele.administrer` | `SignatureNotesGestionnaireTest`, `ScellementRegistreTest`, `SignatureVinaSignControllerTest`, BDD 10, Vitest, e2e `vm13e-vinasign` |
| CA-2 | Sous `VINASIGN`, la ressaisie du mot de passe reste exigée (R-8) ; seule l'empreinte SHA-256 de la forme canonique part vers VinaSign, avec un jeton *client credentials* obtenu par assertion `private_key_jwt` du tenant ; le scellé retient le CMS rendu (`CAdES-VinaSign`, clé = empreinte du certificat du cachet) | `VinaSignTest`, `SignatureVinaSignControllerTest` |
| CA-3 | Le CMS rendu est vérifié avant d'être retenu (empreinte, signature, ancre déclarée, période du certificat) ; VinaSign injoignable, en erreur ou réponse non conforme : 503 `intervention.note.vinasign-indisponible` avec `Retry-After`, aucune signature (R-11, R-12) | `VinaSignTest`, `SignatureVinaSignControllerTest` |
| CA-4 | Une note signée par VinaSign se vérifie **hors ligne** (sans appel à VinaSign), même après un changement de stratégie ; une altération ou un CMS d'un cachet non déclaré est détecté (R-10, R-13) | `VinaSignTest`, `ScellementRegistreTest`, `SignatureVinaSignControllerTest` |
| CA-5 | Le PDF d'une version signée sous `VINASIGN` porte une signature PAdES dont le CMS (horodaté) est rendu par VinaSign sur la plage `ByteRange` ; VinaSign indisponible : 503 ; sans application déclarée : PDF tel quel | `VinaSignTest`, `SignatureVinaSignControllerTest` |
| CA-6 | La section « Signature des notes » propose VinaSign, décrit l'application déclarée (serveur, identifiant client) ou dit qu'aucune ne l'est ; axe-core à 0 dans chaque état | `PageModelesNotes.test.tsx`, e2e `vm13e-vinasign` |
| CA-7 | Application ou ancre illisible au coffre : démarrage refusé ; clé privée jamais dans un `toString`, une réponse ou un journal | `VinaSignTest` |

## 2. Conception

Voir l'ADR 0062.

- **Ports** : `ScellementNotes` et `CachetPdf` inchangés ; nouveaux ports d'application `DisponibiliteSignature` (le gestionnaire
  du choix demande si la stratégie est utilisable par le tenant) et `ApplicationsVinaSign` (lecture des paramètres).
- **Registres** : `ScellementParStrategieAdaptateur` devient un registre de `ScelleurNotes` (plateforme, établissement, VinaSign) ;
  `CachetPdfAdaptateur` un registre de `SignataireCmsPdf` (établissement, VinaSign).
- **Client VinaSign** (`infrastructure.vinasign`) :
  - `ApplicationsVinaSignLues` lit le coffre ;
  - `JetonsVinaSign` obtient le jeton par `private_key_jwt` (Nimbus) et le garde en cache par tenant ;
  - `ClientVinaSign` appelle `POST /api/v1/empreintes/signature` (RestClient, délais bornés, redirections refusées) ;
  - `VerificateurCmsVinaSign` vérifie le CMS par les ancres.
- **Schéma** : `parametres_notes_signature_ck` admet `VINASIGN` ; `signature_note.sceau` passe en `TEXT`.
- **OWASP** :
  - A01 : refus par défaut (route existante).
  - A02 : clé privée au coffre seulement, `toString` masqué ; TLS exigé hors profils local et test.
  - A05 : coffre illisible = démarrage refusé.
  - A08 : CMS vérifié par des ancres déclarées, jamais par le seul certificat qu'il transporte.
  - A10 : SSRF — serveur VinaSign fixé par la configuration, sans redirection.
- **Écarts nommés** :
  - attribut `signing-time` dans le CMS d'empreinte (PAdES strict) ;
  - révocation du cachet non consultée ;
  - signature nominative chez VinaSign (enveloppe et signataire attesté) non retenue ;
  - SDK Java de VinaSign non utilisé tant qu'il n'est pas publié et compatible.

## 3. Essais

| Niveau | Essais | Résultat |
|---|---|---|
| Application | `SignatureNotesGestionnaireTest` (7, dont VinaSign choisi et refusé sans application) | vert |
| Infrastructure | `VinaSignTest` (39) contre la doublure HTTP `VinaSignEssai` : jeton `private_key_jwt` EC et RSA vérifié par la doublure, jeton gardé puis redemandé après une panne, CMS horodaté retenu, vérification hors ligne VinaSign en panne, altérations, cachet non ancré, 12 pannes et réponses non conformes (500, jeton refusé ou absent, CMS absent ou illisible, cachet étranger, expiré ou futur, autre empreinte, SHA-384, sans heure, deux signataires), VinaSign injoignable, PDF PAdES vérifié sur la plage `ByteRange`, coffres illisibles (11 cas) | vert |
| Infrastructure | `SignatureParStrategieTest` (13 : registre des scelleurs et des signataires CMS), `CachetEtablissementTest` (13, inchangé) | vert |
| API sur PostgreSQL | `SignatureCachetsControllerTest` (7, dont 3 VinaSign : cachetage, vérification hors ligne et PDF ; 503 `Retry-After` sans signature ; 409 sans application) | vert |
| BDD | `10-notes-evolutives.md` (+1 scénario) — suite 289/289 | vert |
| Architecture | `ArchitectureTest`, `ResidenceTest`, `ConventionsTestsTest`, Checkstyle | vert |
| Client | Vitest du module `intervention` (125, dont 2 comportements et 2 états axe VinaSign), parité i18n | vert |
| E2E | `vm13e-vinasign.spec.ts`, avec `vm13d-signature` et `ecrans.spec.ts` aux 4 largeurs, pile conteneurisée (2 workers) : 480/480 | vert |

Couverture des classes nouvelles ou modifiées (essais unitaires seuls) : 100 % des lignes pour `ClientVinaSign`, `JetonsVinaSign`,
`RegistreVinaSign`, `VerificateurCmsVinaSign`, `ScellementVinaSignAdaptateur`, `SignataireCmsVinaSign`, `SignataireCmsEtablissement`,
`CachetPdfAdaptateur`, `ScellementParStrategieAdaptateur`.

**Non éprouvé** : un tir contre une instance réelle de VinaSign (bac à sable joignable depuis la pile, à la mise en service de
VinaSign) ; la cause d'une panne VinaSign n'est pas journalisée (une `ExceptionMetier` ne porte pas de cause, comme
`AnnuaireIndisponible`) : le diagnostic se fait par le journal de VinaSign.
