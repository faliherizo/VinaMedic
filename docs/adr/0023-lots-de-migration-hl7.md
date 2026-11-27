# ADR 0023 — Migration des données historiques par lots de messages HL7 rejoués dans la réception courante

- **Statut :** Accepté (version de base, à réviser avec la réponse à Q-05) · **Date :** 2026-11-18

## Contexte
La reprise doit migrer l'historique pertinent ; les extractions, leurs volumes et leur forme ne sont pas connus. La réception HL7 v2 valide déjà chaque message, applique les correspondances du tenant, rapproche les
patients, rejette avec un motif stable et ignore un message déjà traité (MSH-10 par connecteur).

## Options
1. Attendre la réponse sur l'historique à reprendre : aucune migration démontrable.
2. Chargeur spécifique par table cible (CSV vers patients, séjours, cas) : contourne les règles du flux courant, double les
   validations, risque d'attribuer par défaut.
3. **Lots de messages HL7 rejoués dans la réception courante**, avec un rapport de réconciliation conservé.

## Décision
Option 3. Un lot est un fichier texte de messages HL7 (enveloppes FHS/BHS ignorées), découpé au segment MSH, plafonné à 5 000 messages ;
chaque message passe par `RecevoirMessageGestionnaire` dans sa propre transaction. Le rapport (`integration.lot_migration`) compte
messages lus, traités, sans effet, doublons et rejetés, groupe les rejets par cause et garde au plus cinq MSH-10 par cause.

## Conséquences
- (+) Mêmes validations, correspondances et exceptions que le flux courant ; idempotence acquise ; aucun nouveau chemin
  d'écriture dans les modules métier.
- (−) Le lot n'est pas atomique : un rejeu après correction ne retraite que les messages non encore traités.
- (−) Traitement synchrone borné (5 000 messages) ; un volume historique important exigera un traitement planifié par lots (à mesurer,
  JMeter) — ADR à réviser avec les volumes annoncés.
- (−) Les extractions qui ne sont pas en HL7 doivent être converties hors plateforme.

## Reprise dans VinaMedic (27 novembre 2026)
La décision vaut pour l'historique d'antibiogouvernance de la Côte-Nord (consommation, cultures, antibiogrammes : DV-2.17, DV-2.24) :
profondeur et forme sont demandées par [Q-05](../SQCN-SRI-2026-5126-01_Dossier_Analyse/06_questions_client/01_questions_ouvertes.md). Elle tient si les extractions de GespharX, Softmic et eClinibase sont fournies
en messages HL7 (RDE/RAS, ORU, ADT) ; une extraction tabulaire exigera un convertisseur hors plateforme ou un ADR complémentaire.
