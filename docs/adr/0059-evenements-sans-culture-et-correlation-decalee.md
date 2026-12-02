# ADR 0059 — Événements sans culture (toxines) désignés par le tenant, et corrélation à décalage d'une période

- **Statut :** Accepté · **Date :** 2026-12-02 · **Story :** [VM-16b](../stories/VM-16b.md) · **Exigences :** EF-27 (DV-2.26)
- Complète l'[ADR 0056](0056-correlations-par-niveau-et-periode.md) en levant ses deux dettes nommées.

## Contexte
L'ADR 0056 ne compte comme événements que des **isolats en culture**. Or l'infection à *C. difficile* se constate surtout par un
test de **toxine** (ou d'antigène) **sans culture** : le laboratoire transmet une observation qualitative (OBX-3 = l'analyse,
OBX-5 = « positif », « détecté »…), que le module `laboratoire` ne retenait pas. Le décalage temporel (la consommation d'une
période précédant ses effets) avait été écarté faute d'hypothèse de délai. Aucune référence fonctionnelle ne peut être figée (ADR
0005) : ni les codes d'analyse, ni les valeurs dites positives, propres à chaque SIL.

## Options
1. **Deux catalogues désignés par le tenant**, au modèle de l'ADR 0049 : analyses d'événement (`laboratoire.analyses-evenement`,
   ex. « Toxine de *C. difficile* ») et résultats positifs (`laboratoire.resultats-positifs`, ex. « Positif », « Détecté »), chacun
   alimenté par les correspondances par système source. À la réception, une observation dont le code se traduit en analyse d'événement
   et dont la valeur se traduit en résultat positif est retenue dans la version du résultat.
2. **Indicateur d'anomalie HL7 (OBX-8, table 0078 : `POS`, `DET`, `A`)** : standard, mais rarement renseigné pour un test
   qualitatif, et `A` (anormal) ne signifie pas « positif ».
3. **Lier chaque analyse à un organisme** (la toxine compte comme *C. difficile*) : un seul choix au filtre, mais une table de
   liaison de plus à administrer, et un double compte implicite si la culture et la toxine sont positives.
4. Pour le décalage : **un délai configurable** (n périodes) ou **un décalage fixe d'une période**, rendu à côté des corrélations
   immédiates.

## Décision
**Option 1** et **décalage fixe d'une période** :
- **Réception** : `Classement` porte les analyses d'événement positives (au plus 20, sans doublon), persistées dans
  `version_resultat.evenements` (UUID[], index partiel des versions porteuses). Sans l'une des deux désignations, rien n'est retenu.
  Les versions antérieures n'en portent aucune (aucun contenu de message conservé, ENF-021).
- **Port publié `EvenementsLaboratoire`** : compte le **premier événement de chaque usager par analyse** sur la période (version
  courante prélevée dans la période), comme le premier isolat de VM-14. Le périmètre (installation ou unité) est résolu par les
  **présences du parcours** : le séjour du résultat était présent dans une unité retenue au prélèvement ; un résultat sans séjour ne
  compte que sur tout le tenant. Bornes : 10 000 événements et 10 000 présences, sinon `depasse` → 422, jamais une troncature.
- **Filtre `evenements`** : il propose les organismes (culture) puis les analyses d'événement (sans culture). Chaque source ne compte
  que les siennes ; l'incidence additionne les deux.
- **Décalage** : deux synthèses de plus, `consommation-resistance-decalee` et `consommation-evenements-decalee` — par niveau, couples
  (consommation en t − 1, mesure en t), Pearson sur l'ensemble des couples, mêmes règles (≥ 3 points, variance non nulle).

## Conséquences
- (+) Le *C. difficile* se suit tel que les laboratoires le constatent ; rien n'est nommé par le logiciel.
- (+) Le décalage d'une période répond à la question épidémiologique la plus courante sans paramètre à administrer ; le mois ou le
  trimestre choisi au regroupement fixe sa durée.
- (−) Choisir à la fois l'organisme et l'analyse d'un même épisode peut le compter deux fois (culture et toxine positives) : chaque
  valeur est comptée par sa source, sans rapprochement d'épisode. Écart nommé, non signalé à l'écran.
- (−) Un délai autre qu'une période n'est pas proposé ; il s'ajouterait comme une synthèse de plus (OCP) si l'organisme le demande.
