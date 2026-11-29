# ADR 0051 — Antibioprophylaxie : cas chirurgical saisi dans `decision`, stratégies du registre, conformité calculée à la lecture

- **Statut :** Accepté (28 novembre 2026) · **Sert :** EF-28 (DV-2.27) ; EF-10, EF-23, EF-24 · **Story :** [VM-11](../stories/VM-11.md)
- Précise : [ADR 0048](0048-depistage-apres-validation-passage-quotidien-cle-usager-regle.md) (dépistage, boîte d'envoi),
  [ADR 0050](0050-lecture-composee-bornee.md) (lecture composée bornée).

## Contexte
EF-28 demande que le **choix**, le **moment** (avant l'incision) et la **durée** (≤ 24 h) de l'antibioprophylaxie chirurgicale soient
jugés par des règles configurables. Juger le moment et la durée exige l'**heure d'incision** et l'**heure de fin** de la chirurgie.
Or le dossier d'analyse n'en prévoit aucune source : le Bordereau ne liste ni système de bloc opératoire ni message SIU, et les
segments ADT reçus (PR1 compris) sont « à obtenir » (Q-04). Trois questions : **où** vit la chirurgie, **comment** les critères
s'ajoutent au moteur de VM-10 sans le modifier, et **comment** mesurer la conformité d'une période (surveillance qualitative).

## Options
Source de la chirurgie :
1. Inventer un message HL7 (SIU^S12, PR1 d'ADT^A08) et son connecteur. Écartée : aucun établissement ne l'a annoncé ; un connecteur
   sans spécification serait faux au premier message réel.
2. Stocker la chirurgie dans `parcours` (séjours). Écartée pour l'instant : aucun message ne l'alimente, et le cas surveillé
   (type, incision, fin, auteur de la saisie, annulation) est un objet de la surveillance de l'antibioprophylaxie, pas un dossier
   chirurgical.
3. **Cas chirurgical saisi dans `decision`** (pratique des audits d'antibioprophylaxie : relevé du protocole opératoire), derrière
   le port `ActesChirurgicaux` lu par le dépistage. Retenue.

Critères :
a. Une stratégie unique à trois sous-critères. Écartée : trois seuils, trois motifs, trois règles approuvées séparément.
b. **Trois stratégies** (`PROPHYLAXIE_CHOIX`, `PROPHYLAXIE_MOMENT`, `PROPHYLAXIE_PROLONGEE`) ajoutées au registre par leur classe et
   leur enregistrement, sur une base commune `PolitiqueProphylaxie` qui juge **chaque** chirurgie. Retenue.

Conformité d'une période :
i. Enregistrer un verdict à chaque dépistage. Écartée : modifierait le gestionnaire d'évaluation de VM-10 et figerait des verdicts
   qu'une version de règle plus récente ne refait pas.
ii. **Calcul à la lecture** : chaque chirurgie de la période est jugée par chaque règle de prophylaxie en vigueur le jour de son
   incision, sur le même contexte clinique que le dépistage. Retenue, bornée.

## Décision
- **Cas chirurgical** (`decision.chirurgie`) : usager (UUID), type (valeur du catalogue désigné `decision.types-chirurgie`), heures
  locales d'incision et de fin (`TIMESTAMP`, comme RXA-3 en VM-04), source `SAISIE`, auteur ; faits immuables (droits + déclencheur),
  annulation motivée unique sous verrou optimiste (ADR 0040). La saisie et l'annulation publient `ChirurgieEnregistree` ; l'écouteur
  inscrit l'usager à la boîte du dépistage **dans la même transaction** (ADR 0048) : l'alerte suit par le flux existant. Un
  connecteur futur emploiera la même commande ; sa source s'ajoutera à la contrainte `chirurgie_source_ck` par un nouveau changeset.
- **Stratégies** : doses d'induction = prises ciblées entre **24 h avant l'incision** et la fin ; doses postopératoires = après la fin,
  jusqu'à 24 h avant l'incision de la chirurgie suivante. Ces 24 h sont une **borne d'examen**, non un seuil clinique (le moment se
  juge par `minutesAvantMax`, la durée par `dureeMaxHeures`) : elles séparent la prophylaxie d'un traitement antérieur. Paramètres
  communs `typesChirurgie`, `fenetreJours` ; cible commune de VM-10. `TypeCritere` gagne trois constantes, `PolitiquesDepistage.livrees`
  concatène le registre `PolitiquesProphylaxie` : aucun `switch` ni stratégie existante modifiés.
- **Conformité** : `GET /api/v1/decision/antibioprophylaxie/conformite` (`@LectureComposeeBornee`) — période ≤ 92 jours, ≤ 500
  chirurgies (422 au-delà, jamais tronqué), un contexte par usager et jour (`min(aujourd'hui, incision + 30 j)`) ; taux = conformes ÷
  jugées. Le calcul vit dans `application.service.CalculConformiteProphylaxie` (ADR 0050) et lit les règles par `RegleRepository`
  (comme l'évaluation) : c'est un jugement par les stratégies du domaine, pas la lecture d'une vue (écart à la règle « requête =
  vue », assumé ici ; un port de lecture des versions de règle le lèverait). Le registre `PolitiquesProphylaxie` est tiré du registre
  du dépistage (`PolitiquesProphylaxie.parmi`) : une seule source des stratégies.
- **Absence de prophylaxie** : jugée seulement à partir du lendemain de la fin de la chirurgie (les RXA arrivent en différé ;
  le passage quotidien réévalue l'usager suivi) ; le jour même, le critère « moment » est sans objet faute de dose.

## Conséquences
- EF-28 est servi sans interface nouvelle ; l'écart est nommé (Q-10 au client : système de bloc opératoire, PR1 ou SIU ?). Tant que
  la chirurgie est saisie, la surveillance porte sur les cas relevés, non sur toutes les chirurgies.
- Une heure d'administration reçue sans l'heure (RXA-3 à la date seule) serait lue à minuit et jugée précoce : à vérifier sur les
  messages réels (Q-04).
- La conformité coûte une lecture de contexte par usager opéré de la période (≈ 5 requêtes) : 500 chirurgies ≈ 2 500 requêtes,
  d'où la borne et une ligne SLO à mesurer (plan `vm11`).
- La conformité lit la surveillance des molécules au jour du contexte (`incision + 30 j` au plus), non au jour de l'incision : une
  molécule retirée de la surveillance entre-temps n'est plus jugée.
- Les stratégies d'antibioprophylaxie ne jugent que les molécules sous surveillance (EF-24) : la céfazoline doit être placée sous
  surveillance pour être jugée.
- Une alerte émise n'est pas close d'office par l'annulation d'un cas ni par une dose reçue plus tard (choix de VM-10) : le
  pharmacien la traite.
