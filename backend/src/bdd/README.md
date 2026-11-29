# Scénarios BDD des exigences du client

Ce répertoire, au même niveau que `src/main` et `src/test`, contient les **scénarios d'acceptation** de l'appel d'offres
SQO-2627-034-L, écrits en français dans la langue du client et exécutés à chaque construction sur l'API réelle.

```
src/bdd/
├── scenarios/      un fichier Markdown par fonctionnalité : contexte, exigences couvertes, blocs ```gherkin exécutables
├── resources/
│   └── donnees/    jeux de données JSON (aucune valeur métier dans le code des étapes)
└── java/ca/vinaitsolution/vinamedic/bdd/
    ├── ScenariosBddTest.java   suite JUnit Platform qui lance Cucumber
    ├── socle/                  extraction Markdown → Gherkin, contexte Spring, état du scénario, API, profils, jeux de données
    └── etapes/                 définitions d'étapes, une classe par domaine
```

## Principe

1. **Le Markdown est la source.** Chaque `scenarios/NN-domaine.md` décrit la fonctionnalité pour un lecteur métier (exigences
   couvertes, préparation, intention) ; seuls ses blocs ```gherkin sont exécutés. Le parseur Gherkin de Cucumber-JVM ne lisant pas
   le Markdown, une extraction a lieu à l'ouverture de la session de test (`socle/ExtractionAvantDecouverte`, écouteur JUnit
   Platform) : les blocs sont concaténés dans `target/bdd/fonctionnalites/NN-domaine.feature`, jamais modifié à la main.
2. **L'API réelle.** Le contexte Spring est celui des tests d'intégration (`IntegrationPostgres`) : PostgreSQL 17 réel par
   Testcontainers, rôle applicatif soumis à la RLS, chaîne de sécurité complète. Les étapes appellent l'API comme un client.
3. **Un tenant neuf par scénario** (`socle/Monde`) : aucun scénario ne dépend d'un autre ni des données d'un autre.
4. **Des profils réels** (`donnees/profils.json`) : pharmacienne ATB, pilote, approbatrice, microbiologiste, gestionnaire, moteur
   d'interface. Chaque profil reçoit un rôle du tenant portant exactement ses permissions ; elles sont résolues côté serveur (MT-07).
5. **Des données en JSON.** Codes, catalogues, définitions, messages : tout vient de `donnees/*.json`, validé à l'usage (un chemin
   absent nomme le jeu et le chemin).

## Écrire un scénario

- En français, avec `# language: fr` en tête du premier bloc ; mots-clés `Fonctionnalité`, `Contexte`, `Scénario`,
  `Plan du Scénario`, `Exemples`, `Étant donné`, `Quand`, `Alors`, `Et`, `Mais`.
- Les valeurs passées aux étapes sont entre guillemets français : `« SARM »`.
- Un `Plan du Scénario` ne liste que des **clés** du jeu de données (ex. le code d'une définition) ; les valeurs vivent dans le JSON.
- Un scénario vérifie un comportement ; sa première phrase nomme l'exigence du client qu'il prouve.
- Toute nouvelle fonctionnalité est ajoutée à l'[inventaire des scénarios par exigence](../../../docs/SQO-2627-034-L_Dossier_Analyse/04_roadmap/04_scenarios_exigences/README.md).

## Exécuter

```bash
./mvnw test -Dtest=ScenariosBddTest          # scénarios BDD seuls
./mvnw verify                                # avec toutes les portes
```

Rapports : `target/bdd/rapport.html` (lisible) et `target/bdd/rapport.json`.

## Fonctionnalités

| Fichier | Domaine | Exigences principales |
|---|---|---|
| [00-socle](scenarios/00-socle.md) | Chaîne BDD, profils, tenant de référence | ENF-001 |
| [01-surveillance](scenarios/01-surveillance.md) | Surveillance automatisée | A.1, A.3.5, A.5, A.6 ; EF-001, EF-002, EF-019 ; EFT-004, EFT-005 |
| [02-indicateurs](scenarios/02-indicateurs.md) | Taux, courbes, ventilations, exports | A.1.5, A.1.7, A.1.8, A.4, A.7.3, A.7.4 ; B.1.2, B.1.8, B.2, B.12.1 ; EF-007 à EF-009 |
| [03-porteurs-alertes](scenarios/03-porteurs-alertes.md) | Porteurs, alertes, contacts | A.2.1, A.4.2, A.7.6, A.7.7 ; EF-006 |
| [04-parcours-patients](scenarios/04-parcours-patients.md) | Fiche, identifiants, recherche, parcours, précautions | A.1.7, A.4.10, A.7.1, A.7.2 ; B.9.1, B.10.5, B.10.10 ; EF-004, EF-020, EF-023 à EF-027 |
| [05-eclosions](scenarios/05-eclosions.md) | Éclosions | EF-005, EF-021 |
| [06-interoperabilite](scenarios/06-interoperabilite.md) | HL7 v2, migration, SI-SPIN | A.3.2, A.6.1 ; B.6.10, B.7.x ; EF-010, EF-012, EF-013 ; EFT-007 |
| [07-droits-securite](scenarios/07-droits-securite.md) | Droits, révocation, portée, journaux, conservation, portabilité | B.6.5 à B.6.7, B.8, B.9, B.10.13, B.10.14, B.12.1, B.14.1 ; EF-014, EF-017, EF-018 |
| [09-listes-de-travail](scenarios/09-listes-de-travail.md) | Listes de travail par unité, spécialité, usager ; annotation ; export ; transfert du suivi journalisé | EF-09, EF-17, EF-03 ; DV-2.8, DV-2.16 |
| [08-configuration-multitenant](scenarios/08-configuration-multitenant.md) | Isolation, tenant résolu côté serveur, console, correspondances, vues par rôle, aide | EFT-001 à EFT-003, EFT-006, EFT-008 ; EF-016, EF-022 ; B.1.11, B.1.12, B.1.16, B.7.6 |
| [09-interventions](scenarios/09-interventions.md) | Interventions typées, suivi daté, historique immuable, alerte traitée | EF-13 (DV-2.12) ; EF-03, EF-11, EF-34 |
| [11-antibioprophylaxie](scenarios/11-antibioprophylaxie.md) | Antibioprophylaxie chirurgicale : choix, moment, durée, conformité | EF-28 (DV-2.27) ; EF-23 ; EF-03 |
