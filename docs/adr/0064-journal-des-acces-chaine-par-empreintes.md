# ADR 0064 — Journal des accès chaîné par empreintes, vérifié depuis le plus ancien maillon conservé

- **Statut :** Accepté · **Date :** 2026-12-05 · **Story :** [VM-21](../stories/VM-21.md) · **Exigences :** EF-34 (DV-4.8, DV-4.9) ·
  Complète l'ADR 0045 (journal des accès en ajout seul).

## Contexte
EF-34 exige des journaux **immuables** dont **toute altération est détectée**. Le journal de configuration (`audit`, MT-05) est une
chaîne d'empreintes SHA-256 ; le journal des accès (`identite.journal_acces`, ADR 0045) n'était protégé que par le privilège : le rôle
applicatif n'a que `SELECT, INSERT`, mais le propriétaire du schéma ou un accès direct à la base pouvait retoucher ou retirer une
entrée sans laisser de trace. Ce journal est aussi soumis à la rétention (catégorie `JOURNAL_ACCES`, deux ans par défaut) : la
fonction `retention.purger`/`archiver` en retire les entrées les plus anciennes. Chaque module est isolé : `identite` ne peut pas
dépendre des classes de domaine d'`audit`.

## Options
1. **Chaîner le journal des accès dans `identite`**, sur le modèle du journal de configuration : rang, empreinte précédente et
   empreinte par entrée ; tête du tenant verrouillée `FOR UPDATE` ; vérification **depuis le plus ancien maillon conservé** et contrôle
   de la tête en fin de chaîne.
2. **Verser les accès dans le journal de configuration d'`audit`** (une seule chaîne par tenant).
3. **Protéger par la base seule** : déclencheur interdisant `UPDATE`/`DELETE`, sans chaîne.
4. **Ancrer périodiquement** l'empreinte de tête hors de la base (horodatage RFC 3161 ou dépôt WORM).

## Décision
**Option 1.** Le texte canonique empreinté couvre l'empreinte précédente, le rang, l'horodatage ramené à la microseconde et chaque
champ de l'entrée (nature, sujet, méthode, origine, détail), chacun préfixé de sa longueur — un saut de ligne dans un champ ne peut
pas imiter un changement de champ ; un champ absent vaut le texte vide. La tête garde l'horodatage de son maillon, et chaque nouveau
maillon est horodaté **sous le verrou de la tête**, au plus tard de l'horloge et de « tête + 1 µs » : l'ordre des rangs est strictement
celui des horodatages, même entre instances dont les horloges divergent. La rétention, qui retire les horodatages les plus anciens,
retire donc toujours un **préfixe** de la chaîne. La vérification lit la tête et la chaîne dans **un seul instantané** (transaction en
lecture seule, `REPEATABLE READ`), part du plus ancien maillon conservé, rattaché à l'empreinte qu'il déclare, avance par tranches de
100 sur la clé du rang (jamais par décalage), et compare la tête au dernier maillon : un retrait en fin de chaîne est détecté, et une
rétention ou une écriture concurrente n'y produit aucun faux positif. Les entrées antérieures à VM-21 restent **hors chaîne** (colonnes vides) : une empreinte calculée après coup ne
prouverait pas qu'elles sont d'origine. La fonction d'empreinte est un port d'`identite` (SHA-256 en infrastructure), sans dépendance
au module `audit`.

## Options écartées
- **Option 2** : mêle des événements de sécurité à fort volume (chaque connexion) aux modifications de configuration, sérialise les deux
  flux sur une seule tête, et ferait dépendre `identite` d'`audit` (règle 5 d'isolation).
- **Option 3** : ne protège pas contre le propriétaire du schéma, qui peut désactiver un déclencheur ; n'apporte aucune preuve
  vérifiable par un tiers.
- **Option 4** : souhaitable, mais exige un service d'horodatage ou un stockage WORM non encore retenus ; reportée (voir conséquences).

## Conséquences
- Toute retouche d'un champ, tout retrait au milieu ou en fin de chaîne est nommé par son rang (`GET
  /api/v1/acces/journal-acces/verification`, `identite.administrer`).
- **Limite assumée** : le retrait d'un préfixe (les entrées les plus anciennes) n'est pas détectable par la chaîne seule, puisque c'est
  précisément ce que fait la rétention ; il est réservé au propriétaire du schéma, et chaque entrée archivée garde son rang et ses
  empreintes dans l'archive. L'ancrage externe de la tête (option 4) lèverait cette limite.
- **Limite assumée — empreinte sans clé** : SHA-256 sans secret prouve l'intégrité contre le rôle applicatif et contre une retouche
  isolée, pas contre le propriétaire du schéma qui réécrirait toute la chaîne **et** la tête à partir du maillon retouché. Une empreinte
  à clé (HMAC, clé hors de la base) ou l'ancrage externe de la tête (option 4) ferment cette brèche : story **VM-34**.
- **Coût de la vérification** : linéaire dans le nombre de maillons conservés (deux ans d'accès d'un organisme), en une seule requête
  HTTP synchrone. Mesuré au budget T1 (2 s) de la ligne SLO ; au-delà, la vérification incrémentale (reprise depuis le dernier
  maillon vérifié et scellé) et asynchrone est prévue par **VM-34**.
- La tête est un point de sérialisation des écritures d'accès d'un tenant ; une connexion attend au plus la durée d'une insertion.
- La chaîne vide (aucun maillon conservé) est déclarée intègre.
