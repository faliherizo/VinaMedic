# Dossier d'analyse — SQCN-SRI-2026-5126-01

**Acquisition de logiciels de gestion des antibiotiques (solution informatisée d'antibiogouvernance)** — Santé Québec,
CISSS de la Côte-Nord. Dépôt : **17 décembre 2026, 13 h 30** (SEAO). Adjudication au plus bas prix conforme.

**À lire en premier :** [01_analyse/03_validation_appel_offres.md](01_analyse/03_validation_appel_offres.md) — faits qui
engagent, et les deux critères bloquants (DV-1.2, DV-4.1) qui conditionnent la décision de soumissionner.

| Dossier | Contenu |
|---|---|
| [00_sources/](00_sources/) | Les quatre PDF ([pdf/](00_sources/pdf/)) et leur conversion fidèle en Markdown (`scripts/convertir_pdf_ao.py`) |
| [01_analyse/](01_analyse/) | [Synthèse des besoins](01_analyse/01_synthese_besoins_metier.md) · [Périmètre, acteurs, processus](01_analyse/02_perimetre_acteurs_processus.md) · [Validation](01_analyse/03_validation_appel_offres.md) |
| [02_exigences/](02_exigences/) | [Fonctionnelles](02_exigences/01_exigences_fonctionnelles.md) · [Non fonctionnelles](02_exigences/02_exigences_non_fonctionnelles.md) · [Soumissionnaire](02_exigences/03_exigences_soumissionnaire.md) · [Contractuelles](02_exigences/04_exigences_contractuelles.md) · [Traçabilité des 85 critères](02_exigences/05_matrice_tracabilite.md) (générée) · [Opérations par rôle](02_exigences/06_matrice_operations_par_role.md) |
| [03_architecture/](03_architecture/) | [Solution](03_architecture/01_architecture_solution.md) · [C1 à C4](03_architecture/02_c4_c1_a_c4.md) · [MCD](03_architecture/03_mcd_global.md) · [Séquences](03_architecture/04_diagrammes_sequence.md) · [BPMN 2.0](03_architecture/05_bpmn_2_0.md) ([fichiers](03_architecture/bpmn/)) · [Déploiement](03_architecture/06_deploiement.md) · [CI/CD, DevSecOps](03_architecture/07_cicd_devsecops.md) · [Référentiels dynamiques](03_architecture/08_referentiels_dynamiques.md) · [HL7](03_architecture/09_integrations_hl7.md) · [Sécurité](03_architecture/10_securite.md) |
| [04_roadmap/](04_roadmap/) | [Feuille de route, RACI](04_roadmap/01_roadmap.md) |
| [06_questions_client/](06_questions_client/) | [Questions Q-01 à Q-08](06_questions_client/01_questions_ouvertes.md) |

Références : `DV-x.y` critère du Devis (numéro normalisé), `RG-x.yy` Régie, `CT-x.yy` Contrat, `FS-x` Formulaire.

Régénérer : `python3 scripts/convertir_pdf_ao.py` · `python3 scripts/construire_matrice_tracabilite.py` ·
`python3 scripts/generer_bpmn.py`.
