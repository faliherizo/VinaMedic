# ST-20 (A.7.2) — Séjours triés et filtrés selon le sexe et l'âge du patient

**Exigence.** A.7.2 (obligatoire) : trier les données selon les caractéristiques des patients (sexe, âge, spécialité, raison
d'admission, durée d'hospitalisation). Profil à l'admission reçu par l'ADT (PID-7, PID-8), âge seul conservé (ADR 0032).
**Spécification** `e2e/tests/st20-sejours-profil.spec.ts` · **données** `e2e/donnees/st20-sejours-profil.json`.

```gherkin
# language: fr
Fonctionnalité: Liste des séjours selon le profil du patient à l'admission

  Contexte:
    Étant donné une patiente née le 1940-05-10 (sexe F) et un patient né le 1992-03-01 (sexe M), admis le 2026-10-05 par l'ADT
      dans l'installation dédiée, suivis par le même médecin propre au tir

  Scénario: Un âge minimal ne retient que la patiente âgée
    Lorsque l'utilisatrice affiche les séjours d'un âge minimal de 65 ans à l'admission
    Alors seul le séjour de la patiente figure, avec « 86 ans » et le sexe « F »
    Et l'écran ne présente aucune violation d'accessibilité

  Scénario: Un code de sexe ne retient que les séjours de ce sexe
    Lorsque l'utilisatrice affiche les séjours de sexe « M »
    Alors seul le séjour du patient figure, avec « 34 ans »

  Scénario: Le tri par âge décroissant
    Lorsque l'utilisatrice trie les séjours par âge, du plus âgé au plus jeune
    Alors le séjour de la patiente de 86 ans précède celui du patient de 34 ans
```
