# ADR 0061 — Signature des notes par le certificat de l'établissement (cachet ICP), au choix du tenant

- **Statut :** Accepté · **Date :** 2026-12-02 · **Story :** [VM-13d](../stories/VM-13d.md) · **Exigences :** EF-15 (DV-2.14) ·
  **Analyse :** [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md) · Complète l'ADR 0054.

## Contexte
La signature livrée (ADR 0054) scelle la forme canonique d'une version par la clé Ed25519 de la plateforme, après ré-authentification
de la personne. Q-08 demande si la signature doit s'appuyer sur l'infrastructure à clés (ICP) de l'établissement ; sans réponse. Un
document déposé au dossier (ADR 0060) gagne à porter une signature vérifiable **hors de VinaMedic**.

## Options
1. **Sceau de la plateforme seulement** (ADR 0054) : vérifiable par VinaMedic seulement.
2. **Cachet de l'établissement** : certificat X.509 émis par l'ICP de l'établissement à la plateforme, remis par tenant au coffre
   (PKCS#12) ; scellement de la forme canonique et signature **PAdES** du PDF produit.
3. **Signature personnelle par carte ICP** du professionnel : intergiciel et lecteur sur chaque poste.

## Décision
**Options 1 et 2, au choix du tenant** ; l'option 3 est nommée (non retenue : installation sur les postes, contraire au SaaS).
- Le port `ScellementNotes` reçoit le **tenant** ; un aiguilleur choisit la stratégie (`PLATEFORME` par défaut, `ETABLISSEMENT`)
  d'après les paramètres des notes du tenant.
- `ETABLISSEMENT` : clé et chaîne lues au coffre (`VINAMEDIC_NOTES_CERTIFICATS`, JSON {tenant: PKCS#12 base64 + mot de passe}),
  jamais en base ni en journal ; algorithme selon la clé (SHA256withRSA, SHA256withECDSA) ; identifiant de clé = empreinte
  SHA-256 du certificat. Signature **refusée** (409 `intervention.note.certificat-invalide`) si le certificat est expiré, pas encore
  valide, ou absent pour un tenant qui l'a choisi.
- Vérification : le certificat est retrouvé par son **empreinte** (identifiant de clé du scellé) parmi les certificats déclarés du
  tenant, courant et retirés — comme les clés Ed25519 retirées (ADR 0054) ; la stratégie est déterminée par l'algorithme du scellé,
  pas par le paramètre courant du tenant.
- **PDF** : sous `ETABLISSEMENT`, le PDF de la version signée (impression et dépôt) porte une signature PAdES B-B (CMS détaché,
  certificat inclus) ; la mention de signature visible reste celle de la personne.
- **Révocation** non consultée (pas d'accès OCSP/LCR depuis la plateforme vers l'ICP de l'établissement) : nommée.

## Conséquences
- (+) DV-2.14 servi quelle que soit la réponse à Q-08 ; le PDF déposé est vérifiable par le DCI et tout lecteur PDF.
- (+) Le domaine ne change pas : la signature reste un comportement de l'agrégat (ADR 0054), seule l'infrastructure de scellement
  varie.
- (−) Secret de plus au coffre, par tenant ; rotation : un nouveau certificat signe les nouvelles notes ; l'ancien, déclaré retiré
  (certificat seul, sans clé), garde les anciennes vérifiables.
- (−) Pas de non-répudiation individuelle par carte (option 3) ; à reprendre si l'établissement l'exige.
