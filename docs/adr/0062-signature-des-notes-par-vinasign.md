# ADR 0062 — Signature des notes par VinaSign (empreinte cachetée et horodatée), troisième stratégie du tenant

- **Statut :** Accepté · **Date :** 2026-12-03 · **Story :** [VM-13e](../stories/VM-13e.md) · **Exigences :** EF-15 (DV-2.14) ·
  **Analyse :** [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md) (R-11 à R-13) · Complète les
  ADR 0054 et 0061.

## Contexte
Les stratégies livrées scellent la note par la clé de la plateforme (ADR 0054) ou par le certificat de l'établissement (ADR 0061).
Deux écarts restaient nommés : **aucun horodatage d'autorité** (l'heure est celle de la plateforme) et une ICP d'établissement à
remettre au coffre pour obtenir une signature vérifiable hors de VinaMedic. Vina IT Solution opère **VinaSign**
(`~/project/VinaSign`), plateforme de signature qui offre un mode **empreinte** (VS-ADR-005) : l'application envoie le SHA-256 de son
document, VinaSign rend un **CMS détaché** (CAdES-B, `signingCertificateV2`, chaîne incluse) signé par le **cachet de
l'organisation** (VS-ADR-006) et **horodaté RFC 3161** lorsqu'une autorité est configurée. Aucune donnée de santé ne quitte
VinaMedic.

## Options
1. **Empreinte cachetée, d'application à application** (`POST /api/v1/empreintes/signature`, portée `empreintes-signer`) : la
   personne se ré-authentifie dans VinaMedic (R-8), VinaMedic fait sceller l'empreinte par VinaSign ; synchrone.
2. **Enveloppe `EMPREINTE` et signataire attesté** (VS-ADR-007) : la personne signe dans l'iframe VinaSign (`@vinasign/embed`),
   assertion `amr` jointe ; asynchrone (webhooks, état « en attente de signature »), signature nominative chez VinaSign.
3. **Consommer VinaSign par son SDK Java** (`vinasign-client`) plutôt que par son contrat HTTP.

## Décision
**Option 1**, au choix du tenant, comme troisième stratégie `VINASIGN` ; l'option 2 est nommée (suite possible : elle ajoute la
signature nominative au prix d'un parcours asynchrone). L'option 3 est **écartée pour l'instant** : le SDK n'est publié dans aucun
registre (la CI et l'image ne peuvent le résoudre) et vise Jackson 2, PDFBox 2 et Spring Boot 3.5 (VinaMedic : Jackson 3, PDFBox 3,
Boot 4.1 — PDFBox 2 et 3 partagent leurs paquets). VinaMedic parle le **contrat HTTP v1** ; on basculera sur le SDK quand il sera
publié et compatible.

- **Identité de l'application, par tenant** : chaque tenant est une organisation VinaSign, avec son application cliente. Coffre
  `VINAMEDIC_NOTES_VINASIGN_APPLICATIONS` : JSON {tenant: {clientId, kid, clePrivee (PKCS#8 Base64, RSA ou EC P-256)}}, lu au
  démarrage (illisible : démarrage refusé), jamais en base ni en journal. Jeton OAuth 2.0 *client credentials* authentifié par
  assertion **`private_key_jwt`** (RFC 7523 ; RS256 ou ES256 selon la clé), en cache par tenant jusqu'à 30 s de son échéance.
- **Signer** : empreinte SHA-256 de la forme canonique (la même que les autres stratégies) envoyée en hexadécimal ; le CMS rendu est
  **vérifié avant d'être retenu** (R-12) ; scellé : `algorithme = CAdES-VinaSign`, `sceau` = CMS en Base64, `cle` = empreinte du
  certificat du cachet. VinaSign injoignable, en erreur ou réponse non conforme : **503** `intervention.note.vinasign-indisponible`
  avec `Retry-After`, aucune signature partielle (R-11).
- **Vérifier, hors ligne** (VS-ADR-005 : « vérifiable avec VinaSign ou sans lui ») : l'attribut `messageDigest` du CMS égale
  l'empreinte recalculée, la signature est valide par le certificat inclus, ce certificat est une **ancre déclarée**
  (`VINAMEDIC_NOTES_VINASIGN_ANCRES`, PEM) ou émis par l'une d'elles, et l'heure de signature tombe dans sa période de validité. La
  vérification n'appelle jamais VinaSign : elle tient si VinaSign est indisponible ou disparaît.
- **Choisir `VINASIGN`** sans application déclarée pour le tenant : **409** `intervention.signature.vinasign-non-configure`.
- **PDF** : sous `VINASIGN`, le PDF de la version signée porte une signature PAdES dont le CMS est rendu par VinaSign sur
  l'empreinte de la plage `ByteRange` (horodaté). VinaSign indisponible à l'impression ou au dépôt : **503** (le dépôt, rejouable,
  reprend plus tard) plutôt qu'un PDF non cacheté — une panne passagère ne doit pas produire un document moins probant ; une
  stratégie sans application déclarée rend le PDF tel quel (comme l'ADR 0061).
- **Ouverture à l'ajout** : l'aiguillage `?:` de l'ADR 0061 devient un **registre de scelleurs** (un par stratégie : signer, se
  reconnaître à l'algorithme d'un scellé, vérifier, dire s'il est disponible pour le tenant) et un registre de **signataires CMS**
  pour le PDF ; une stratégie de plus (DSQ, option 2) s'ajoute sans modifier l'aiguilleur.
- **Sceau** : la colonne `signature_note.sceau` passe en `TEXT` (un CMS horodaté, chaîne comprise, dépasse 700 caractères).

## Conséquences
- (+) Horodatage d'autorité (RFC 3161) sur la note **et** sur le PDF ; signature vérifiable hors de VinaMedic sans ICP
  d'établissement ; aucune donnée de santé transmise (une empreinte seulement).
- (+) Vérification indépendante de la disponibilité de VinaSign ; le domaine ne change pas (une valeur d'énumération de plus).
- (−) Dépendance d'exécution à VinaSign pour **signer** et **imprimer** sous cette stratégie (503 rejouable) ; chaque impression
  consomme une signature d'empreinte facturée par VinaSign.
- (−) Le CMS d'empreinte porte l'attribut `signing-time`, que le profil PAdES de base proscrit (l'heure figure dans le dictionnaire
  de signature) : les lecteurs l'acceptent, un validateur strict l'avertit. À lever par une évolution de VinaSign (CMS « PAdES » sur
  empreinte).
- (−) La révocation du certificat du cachet n'est pas consultée à la vérification (ancres déclarées) ; l'horodatage la rend
  vérifiable ultérieurement par un tiers.
- (−) Le contrat OpenAPI v1 publié par VinaSign décrit mal cette route (collision des schémas `Demande` et `Signature` avec ceux de
  la marque et du signataire) : la doublure d'essai suit le contrôleur de VinaSign ; à corriger côté VinaSign.
