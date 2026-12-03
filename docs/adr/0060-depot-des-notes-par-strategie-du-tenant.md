# ADR 0060 — Dépôt des notes signées au dossier de l'usager, par stratégie choisie par le tenant

- **Statut :** Accepté · **Date :** 2026-12-02 · **Story :** [VM-13c](../stories/VM-13c.md) · **Exigences :** EF-14 (DV-2.13), EF-16
  (DV-2.15) · **Analyse :** [dépôt et signature des notes](../analyse-metier/01-depot-et-signature-des-notes.md)

## Contexte
DV-2.13 exige que les notes évolutives soient « déposées au dossier de l'usager » (critère OUI/NON). La cible et le moyen dépendent
de l'établissement (Q-06, sans réponse) : DCI par le moteur d'interface (HL7), système de numérisation, ou aucun dépôt automatique
au démarrage. Aucune interface sortante n'existe dans la plateforme ; le Bordereau ne prévoit pas de développement chez le client.

## Options
1. **Attendre Q-06** : critère non servi au dépôt de la soumission.
2. **Une seule voie, HL7 MDM^T02** (D-01, option privilégiée) : ne sert pas un établissement qui archive par numérisation.
3. **Stratégies choisies par le tenant**, derrière un port de dépôt : `AUCUN`, `HL7_MDM` (MLLP vers le moteur d'interface),
   `RECUPERATION` (le système de l'établissement récupère le document par l'API et accuse réception). Boîte d'envoi persistante.
4. **Pousser un fichier** (SFTP ou partage) dans le réseau de l'établissement : flux entrant de l'infonuagique vers le réseau
   clinique, à faire autoriser ; secrets d'accès de plus.

## Décision
**Option 3.**
- **Déclenchement** : la signature d'une version crée un **dépôt** dans la même unité de travail (service `DepotsNotes` du module
  `intervention` : la note et son dépôt sont écrits ensemble ou pas du tout) si la stratégie du tenant n'est pas `AUCUN` ; la stratégie est figée sur le dépôt (un changement ultérieur ne le touche pas).
- **Boîte d'envoi** `intervention.depot_note` (tenant, note, version, stratégie, statut `EN_ATTENTE` / `DEPOSE` / `ECHEC`,
  tentatives, motif codé, identifiant du message, instants) ; RLS forcée ; un planificateur traite les dépôts `HL7_MDM` en attente,
  au plus 5 tentatives, puis `ECHEC` ; un dépôt en échec se **rejoue** (permission `intervention.depot.administrer`).
- **HL7_MDM** : MDM^T02 pour la première version déposée d'une note, MDM^T10 pour les suivantes (TXA-12 : identifiant unique du
  document, TXA-13 : document remplacé) ; PID-3 n° de dossier, PV1-19 n° d'admission, TXA-2 code de type de document, TXA-17
  statut `AU` (authentifié), TXA-22 signataire et instant ; OBX-2 `ED`, PDF/A en base64. Transport **MLLP** vers l'hôte et le port
  déclarés par le tenant (TLS au choix) ; déposé à l'accusé `AA`. Le socket sortant est confiné à
  `intervention.infrastructure.dossier.adaptateur` : la règle d'architecture qui confine les sockets au transport MLLP entrant et à
  l'annuaire nomme ce seul paquet de plus (aucun autre code de l'application ne peut ouvrir de connexion réseau brute).
- **RECUPERATION** : `GET /api/v1/intervention/depots` (en attente, paginé), `GET /depots/{id}/document` (PDF), `POST
  /depots/{id}/accuse` — permission `intervention.depot.recuperer`, attribuée au compte de service du système de l'établissement.
- **Divulgation** : chaque production du PDF déposé est consignée au journal de preuve (`NOTE_DEPOSEE`) avant lecture.
- **DSQ** non retenu (analyse §3) : une stratégie de plus derrière le même port si le client le confirme.

## Conséquences
- (+) DV-2.13 servi quelle que soit la réponse à Q-06 ; choix et paramètres sont des données du tenant (ADR 0005).
- (+) Fiable : dépôt persistant avant tout envoi, rejouable ; aucun envoi perdu si le moteur est indisponible.
- (+) La récupération garde l'établissement maître de son pare-feu.
- (−) Le transport MLLP sortant traverse le lien de l'établissement (tunnel IPsec de l'exploitation) : l'hôte déclaré doit être dans
  les réseaux permis, comme l'annuaire (ADR 0045, 0058) — protection contre la falsification de requêtes vers le réseau interne.
- (−) Le DSQ et la poussée de fichier restent hors périmètre ; nommés.
