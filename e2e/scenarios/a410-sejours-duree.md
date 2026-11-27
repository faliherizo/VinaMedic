# A.4.10 et A.7.2 — Séjours filtrés par durée d'hospitalisation et par médecin

**Exigences.** A.4.10 (rapport de durée d'hospitalisation), A.7.1 (lieu, durée, service, médecin), A.7.2 (trier selon la spécialité,
la raison d'admission, la durée).
**Spécification** `e2e/tests/a410-sejours-duree.spec.ts` · **données** `e2e/donnees/a410-sejours-duree.json`.

```gherkin
# language: fr
Fonctionnalité: Liste des séjours d'une installation

  Contexte:
    Étant donné, dans une installation dédiée, un séjour court (2 jours) et un séjour long (9 jours), clos par le système d'admission
    Et un médecin traitant différent pour chacun

  Scénario: Les séjours se filtrent par durée minimale
    Lorsque l'utilisatrice affiche les séjours de l'installation d'une durée d'au moins 5 jours
    Alors seul le séjour long figure, avec sa durée « 9 jours »
    Et l'écran ne présente aucune violation d'accessibilité

  Scénario: Les séjours se filtrent par durée maximale et se trient du plus long au plus court
    Lorsque l'utilisatrice affiche les séjours d'au plus 5 jours
    Alors seul le séjour court figure, avec sa durée « 2 jours »

  Scénario: Les séjours se filtrent par médecin traitant
    Lorsque l'utilisatrice affiche les séjours du médecin du séjour long
    Alors seul le séjour long figure
```
