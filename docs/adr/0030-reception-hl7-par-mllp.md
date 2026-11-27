# ADR 0030 — Réception HL7 par MLLP : un écouteur par connecteur, tenant fixé par l'exploitant, accusés en mode original

- **Statut :** Accepté · **Date :** 2026-11-19 (accepté le 2026-11-20, version de base livrée)

## Contexte
Les établissements échangent les messages HL7 v2 par **socket TCP/IP avec MLLP** (DV-2.20, DV-2.21). La plateforme reçoit l'HL7 v2 par HTTPS
authentifié : le tenant vient du jeton (ADR 0004), le connecteur du chemin. MLLP n'a ni jeton ni chemin : une connexion TCP,
des trames `0x0B … 0x1C 0x0D`, et un accusé HL7 attendu pour chaque message. Le moteur d'interface de l'organisme (décision ouverte D-04) est un client TCP qui ne sait ni obtenir un jeton OIDC ni ajouter d'en-tête. L'installation est dédiée, sur les serveurs de
l'organisme (ADR 0024).

## Options
### Identifier le tenant et le connecteur
1. **Un port par connecteur**, associé par l'exploitant (configuration de l'installation) à un tenant et à un code de connecteur.
2. Un port partagé, **routage par le contenu** (MSH-5 application réceptrice, MSH-6 établissement récepteur) : le tenant serait
   déduit d'une donnée fournie par l'émetteur — l'équivalent d'un en-tête, interdit par l'ADR 0004.
3. Un port partagé, **routage par le certificat client** (TLS mutuel : sujet du certificat → connecteur) : un seul port, identité forte ;
   mais rend le TLS mutuel obligatoire et couple la plateforme à la PKI de l'organisme, que nous ne connaissons pas.
4. Association port → connecteur **dans la base**, administrée depuis la console : ouvrir un port est une décision d'exploitation (pare-feu,
   réseau) qu'aucun administrateur de tenant ne doit prendre ; la configuration de l'installation suffit.

### Bibliothèque
a. **HAPI HL7v2** (`hapi-base`, serveur MLLP intégré) : complet, mais lourd, avec son propre analyseur, alors que l'analyseur maison
   couvre le sous-ensemble utile ; absent du dépôt Maven local.
b. **Netty** : performant, mais une dépendance et un modèle asynchrone de plus pour quelques connexions persistantes.
c. **Sockets du JDK et fils virtuels** (Java 25) : un fil par connexion, code bloquant simple, aucune dépendance.

### Accusé
- **Mode original** (MSA-1 AA/AE/AR) ou mode amélioré (accusé de réception CA/CE/CR puis applicatif) : le mode amélioré exige un second
  canal vers le moteur et la conservation des messages en attente.

## Décision
- **Option 1** : un écouteur par connecteur, déclaré dans les propriétés de l'installation (`vinamedic.integration.mllp.ecouteurs[]` : port,
  tenant, connecteur, TLS, mutuel, adresses autorisées). Le tenant d'un écouteur est **une décision de l'exploitant**, jamais une donnée du
  message ; il reste contrôlé à chaque message (inscrit, actif, module `integration` actif). L'option 3 reste possible plus tard comme
  mode supplémentaire (même cas d'utilisation, autre résolution du connecteur).
- **Option c** : sockets du JDK (`SSLServerSocket`), un fil virtuel par connexion, traitement séquentiel par connexion, cycle de vie
  `SmartLifecycle`.
- **Mode original** : AA (appliqué, sans effet, doublon), AE (mis en exception, motif stable dans ERR), AR (illisible, connecteur ou
  tenant refusé, erreur technique). Le mode amélioré n'est pas pris en charge tant que l'organisme ne l'exige pas.
- TLS par défaut ; un écouteur sans TLS n'est accepté qu'avec une liste d'adresses autorisées, sinon l'application refuse de démarrer.
- `RecevoirMessageGestionnaire` est réutilisé tel quel derrière un gestionnaire de transport sans jeton ; l'HTTPS reste disponible.

## Conséquences
- (+) MLLP pris en charge sans dupliquer une règle de réception ; même idempotence, mêmes exceptions, même absence de contenu
  conservé ; la relance reste celle du moteur, qui retient les messages en AE.
- (+) Isolation des tenants préservée : un message ne peut pas choisir son tenant ; testée par un cas dédié (connecteurs de même code
  dans deux tenants).
- (+) Aucune dépendance nouvelle ; tests d'intégration sur un vrai socket, ports éphémères.
- (−) Autant de ports que de flux (pour la Côte-Nord : GespharX, Softmic, eClinibase, Med-Urge, Stat-Urgence ; Q-04) : règles de pare-feu et certificat à prévoir par
  l'exploitant ; documenté dans le guide d'installation dédiée.
- (−) Ajouter un connecteur MLLP exige une modification de la configuration de l'installation et un redémarrage (pas d'ouverture de port
  à chaud dans la version de base).
- (−) Le traitement séquentiel par connexion borne le débit d'un flux à la latence d'un message (~ 50 messages/s attendus, à mesurer
  par le tir `st15`) ; un moteur qui ouvre plusieurs connexions pour un même flux perd la garantie d'ordre — à proscrire dans le guide.
- (−) Le passage au mode d'accusé amélioré, s'il est exigé, demandera un ADR complémentaire.

## Mise en œuvre (20 novembre 2026)
- `ReceptionTransportGestionnaire` (application) : contrôles du tenant (inscrit et actif, module `integration` actif), réception HTTP
  inchangée, issue traduite en accusé par le service pur `AccuseHl7` (domaine) ; MSA-3 porte le code stable, ERR-3 aussi à
  partir de la version 2.5 ; les valeurs reprises de MSH sont débarrassées des séparateurs et bornées (aucune injection de champ).
- Infrastructure `integration.infrastructure.mllp` : `EcouteurMllpAdaptateur` (`SmartLifecycle`, port `EtatEcouteurs`), `EcouteMllp`
  (acceptation, adresses autorisées, plafond, métriques), `ConnexionMllp` (fil virtuel, TLS, ordre, inactivité, arrêt),
  `LecteurTrameMllp`, `FiltreAdresses` (littéraux seulement : aucun DNS), `CodageMessage`, `ContexteTls` ; règle ArchUnit
  `socketsConfinesAuTransportMllp`.
- Configuration `vinamedic.integration.mllp.ecouteurs[]` (aucun par défaut) ; une section `tls` explicite est exigée (TLS actif ou, en clair,
  avec adresses autorisées). La pile Docker déclare un écouteur de démonstration en clair, restreint aux réseaux privés.
- Bornes (revue d'architecture) : taille de trame vérifiée à chaque octet conservé (`0x1C` isolés compris), durée maximale d'une trame
  (`delais.trame`, 30 s) et de la poignée de main TLS (`delais.poignee-de-main`, 10 s), lecture tamponnée ; admission refusée dès
  l'arrêt demandé ; jeu de caractères et valeurs numériques validés au démarrage ; erreur technique journalisée par sa seule classe
  (le message d'une exception de base de données peut reprendre des valeurs du message HL7).
- Limites assumées de la version de base : en TLS mutuel, tout certificat émis par une autorité du magasin de confiance est admis (aucun
  lien entre le nom du certificat et le connecteur) : le magasin de confiance d'un écouteur ne doit contenir que l'autorité ou le
  certificat du moteur d'interface. En TLS simple, le serveur est authentifié mais pas le client : l'exploitation doit alors restreindre
  les adresses autorisées. Un filtrage par nom de certificat pourra s'ajouter (même cas d'utilisation) si l'organisme l'exige.
- Hors version de base : indicateur de santé `mllp` ; mode d'accusé amélioré. Le plan JMeter `st15` envoie des trames MLLP par
  un échantillonneur Groovy.
