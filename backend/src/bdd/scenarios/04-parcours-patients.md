# 04 — Fiche patient, identifiants, recherche et parcours régional

| Exigences couvertes | Jeu de données | Étapes |
|---|---|---|
| EF-17 (DV-2.16 : localiser l'usager, suivre son parcours, trier par caractéristiques), EF-21 (DV-2.20) et EF-22 (DV-2.21 : ADT d'eClinibase), EF-34 (démasquage consigné) ; ENF-07, ENF-08 (identifiants chiffrés) — socle hérité, [ADR 0006](../../../docs/adr/0006-identifiants-patient-configurables.md) | [`parcours.json`](../resources/donnees/parcours.json) | `EtapesParcoursPatients`, `EtapesCommunes` |

**Ce que le client attend.** Une fiche patient régionale unique par tenant, avec des identifiants typés (NAM, dossiers par
installation) **chiffrés** sur le serveur et **masqués** à l'affichage ; leur démasquage exige une permission, un motif, et laisse
une trace. La recherche se fait par nom et date de naissance ou par valeur exacte d'identifiant, sans jamais la placer dans l'URL. Le
parcours d'un patient (admission, transferts, sortie) est suivi en temps réel dans toutes les installations, avec ses isolements.

```gherkin
# language: fr
Fonctionnalité: Fiche patient, identifiants, recherche et parcours régional

  Contexte:
    Étant donné le tenant de référence configuré par la pilote
```

## Fiche patient et identifiants protégés (EF-023, EF-024, EF-026 ; B.10.5, B.10.10 ; ENF-003)

```gherkin
  Scénario: La fiche présente le patient avec un NAM masqué
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » ouvre la fiche du patient
    Alors la fiche présente le nom, le prénom, la date de naissance et le NAM masqué

  Scénario: La valeur d'un identifiant n'est stockée que chiffrée
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Alors la valeur du NAM n'est stockée qu'en chiffré dans la base
```

## Recherche d'un patient (EF-020, EF-025)

```gherkin
  Scénario: Un patient est trouvé par le début de son nom et sa date de naissance
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » recherche un patient par le début du nom et la date de naissance du jeu
    Alors la recherche trouve le patient

  Scénario: Une autre date de naissance exclut le patient
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » recherche un patient par le début du nom et une autre date de naissance
    Alors la recherche ne trouve personne

  Scénario: Un patient est trouvé par la valeur exacte de son NAM, transmise dans le corps de la requête
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » recherche un patient par la valeur exacte de son NAM
    Alors la recherche trouve le patient

  Scénario: Un NAM voisin ne trouve personne
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » recherche un patient par un NAM voisin
    Alors la recherche ne trouve personne
```

## Démasquage motivé et consigné ; sensibilité élevée (EF-026, EF-027 ; B.9.1 ; ENF-030)

```gherkin
  Scénario: Le démasquage motivé rend la valeur et laisse une trace au journal des consultations
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pilote » démasque le NAM avec le motif du jeu
    Alors la valeur complète du NAM est rendue
    Et le journal des consultations consigne le démasquage, son acteur et son motif

  Scénario: Le démasquage exige sa permission distincte
    Étant donné la conseillère crée la fiche du patient du jeu avec son NAM
    Quand « pharmacienne ATB » démasque le NAM avec le motif du jeu
    Alors la réponse a le statut 403

  Scénario: Un type d'identifiant de sensibilité élevée est inactif et ne s'active pas sans justification
    Quand la pilote crée le type d'identifiant NAS, de sensibilité élevée
    Alors le type NAS est inactif
    Quand la pilote demande son activation sans justification
    Alors la réponse a le statut 400
    Et la réponse est refusée avec le code « referentiel.type-identifiant.justification-requise »
```

## Parcours régional et isolements (EF-004, EF-020 ; A.1.7, A.4.10, A.7.1, A.7.2)

```gherkin
  Scénario: Le séjour retrace l'admission, le transfert et la sortie reçus du système d'admission
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Quand « pharmacienne ATB » consulte les séjours du patient
    Alors le séjour de Hull retrace l'admission, le transfert et la sortie, dans l'ordre

  Scénario: La chronologie régionale réunit les séjours de deux installations
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Et le même patient admis ensuite à l'urgence de Gatineau
    Quand « pharmacienne ATB » consulte les séjours du patient
    Alors la fiche réunit les séjours des deux installations

  Scénario: Les séjours d'une installation se filtrent par durée d'hospitalisation
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Quand « pharmacienne ATB » liste les séjours de Hull de la période, d'au moins 3 jours
    Alors la liste compte 1 séjour de 5 jours

  Plan du Scénario: Les séjours d'une installation se filtrent par sexe et par âge à l'admission (EF-17)
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Quand « pharmacienne ATB » liste les séjours de Hull de la période, de sexe « <sexe> », âgés de <minimum> à <maximum> ans
    Alors la liste compte <nombre> séjours, chacun d’une patiente de 41 ans à l’admission

    Exemples:
      | sexe | minimum | maximum | nombre |
      | F    | 40      | 45      | 1      |
      | M    | 40      | 45      | 0      |
      | F    | 65      | 150     | 0      |

```

## Taux de réadmission (A.4.11, ST-18)

Un séjour index est un séjour de Hull sorti dans la période ; une réadmission est l'admission du même patient, dans toute installation
de l'organisation, au plus tard au terme du délai (30 jours par défaut).

```gherkin
  Scénario: Une réadmission à Gatineau 12 jours après la sortie de Hull compte dans le taux à 30 jours
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Et le même patient réadmis à l'urgence de Gatineau 12 jours après sa sortie de Hull
    Quand « microbiologiste » calcule le taux de réadmission de Hull sur la période du jeu, avec un délai de 30 jours
    Alors la réponse a le statut 403
    Quand « pharmacienne ATB » calcule le taux de réadmission de Hull sur la période du jeu, avec un délai de 30 jours
    Alors le taux de réadmission est de « 100.00 » %, pour 1 réadmission sur 1 séjour sorti

  Scénario: Une réadmission au-delà du délai ne compte pas
    Étant donné le patient admis à l'urgence de Hull, transféré en médecine puis sorti
    Et le même patient réadmis à l'urgence de Gatineau 12 jours après sa sortie de Hull
    Quand « pharmacienne ATB » calcule le taux de réadmission de Hull sur la période du jeu, avec un délai de 7 jours
    Alors le taux de réadmission est de « 0.00 » %, pour 0 réadmission sur 1 séjour sorti
```
