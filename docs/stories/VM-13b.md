# VM-13b — Suites des notes évolutives : types de document proposés, signature tirée par le plan de mesure

Exigences : **EF-14** (DV-2.13), **EF-15** (DV-2.14). Modules : `intervention`, `identite` (jeu `volume`), client. Suite de
[VM-13](VM-13.md) ([ADR 0054](../adr/0054-notes-evolutives-scellees-pdfa.md)).

## 1. Critères d'acceptation

| CA | Critère | Preuve |
|---|---|---|
| CA-1 | `GET /api/v1/intervention/types-documents` rend les valeurs du catalogue désigné pour `intervention.types-documents`, par ordre puis code, avec leurs libellés et leur état (en vigueur ou retirée) ; lecture permise à `intervention.lire` ou `intervention.modele.administrer`, refusée sinon (403) ; aucun catalogue désigné : liste vide | `NotesControllerTest` (2), matrice du pentest |
| CA-2 | La modale d'un modèle propose le type de document dans une liste native (« Libellé (CODE) ») au lieu d'un code saisi ; seuls les types en vigueur sont proposés, plus le type actuel d'un modèle s'il a été retiré, marqué « retiré du catalogue » et choisi ; sans catalogue désigné, l'écran invite à en désigner un ; une lecture en échec est annoncée ; axe-core à 0 dans chaque état | `notes.test.ts`, `PageModelesNotes.test.tsx`, e2e `vm13-notes-evolutives` |
| CA-3 | Le jeu `volume` porte, pour ses tenants fictifs, la connexion locale active, le compte local du sujet des jetons de mesure (mot de passe de démonstration public), les réseaux internes de la machine de tir et la permission de signer ; le profil `perf` lève la borne des ressaisies ; le plan `vm13` tire la signature sur la version lue | changeset `identite:volume-vm13b-signature` (chargement vérifié sur PostgreSQL), plan `vm13`, ligne SLO |

## 2. Conception

- Requête `ListerTypesDocumentsGestionnaire` (`@ReferentielBorne`) sur le port `TypesDocuments` existant ; contrôleur
  `TypesDocumentsController` ; règle `ReglesAccesNotes` (refus par défaut conservé).
- Client : port `NotesGateway.listerTypesDocuments`, clé de cache préfixée du tenant, règle `typesDocumentProposes`, composant
  `ChoixTypeDocument` (liste native `ChampSelection`).
- **OWASP** : lecture seule, tenant du jeton, référentiel borné ; aucune donnée personnelle.

## 3. Hors périmètre, nommé : VM-13c

Bloqués par des **questions ouvertes au client**, sans réponse à ce jour ; rien n'est bâti sur une hypothèse :
- **Dépôt au dossier de l'usager** (D-01, **Q-06**) : la cible (dossier local, DSQ, numérisation) et le moyen (HL7 MDM^T02, dépôt de
  fichier) restent à confirmer. DV-2.13 est servi aujourd'hui par l'impression et la sauvegarde en PDF/A (« selon le besoin »).
- **Signature par l'infrastructure à clés de l'établissement** (D-02, **Q-08**) : le sceau applicatif Ed25519 reste en place
  (ADR 0054) ; un adaptateur ICP le remplacera derrière le même port si Q-08 l'exige.

## 4. Essais

API (2), règle (4), écran (Vitest + axe : 4 essais et un état de plus), passerelle (1), e2e `vm13-notes-evolutives` complétée
(compilée, jouée en fin de série), BDD `10-notes-evolutives.md` (+2), plan JMeter `vm13` (types de document, signature).
