# Documentation VinaMedic

VinaMedic est la solution d'**antibiogouvernance** de Vina IT Solution inc. : dépistage des opportunités d'intervention,
alertes, interventions et notes évolutives signées, consommation (DDD, DOT, LOT), antibiogrammes cumulés et rapports. Elle reprend
le socle de la plateforme PCI (organismes, identité, référentiels, audit, intégration HL7, usagers, parcours, laboratoire) ; les
modules propres à la prévention des infections n'en font pas partie.

## Le besoin : appel d'offres SQCN-SRI-2026-5126-01

Santé Québec — CISSS de la Côte-Nord ; dépôt par le SEAO le **17 décembre 2026 à 13 h 30**. Références : `DV-x.y` Devis (grille de
conformité), `RG-x.yy` Régie, `CT-x.yy` Contrat, `FS-x` Formulaire.

| Besoin | Document |
|---|---|
| **À lire en premier** : faits qui engagent, critères bloquants (DV-1.2, DV-4.1), décision de soumissionner | [Validation de l'appel d'offres](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/03_validation_appel_offres.md) |
| Dossier d'analyse complet (sources, analyse, exigences, architecture, feuille de route, questions) | [SQCN-SRI-2026-5126-01_Dossier_Analyse/](SQCN-SRI-2026-5126-01_Dossier_Analyse/README.md) |
| Besoin métier, acteurs, processus | [Synthèse](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/01_synthese_besoins_metier.md) · [Périmètre et acteurs](SQCN-SRI-2026-5126-01_Dossier_Analyse/01_analyse/02_perimetre_acteurs_processus.md) |
| Exigences et traçabilité des 85 critères | [Fonctionnelles](SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/01_exigences_fonctionnelles.md) · [Non fonctionnelles](SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/02_exigences_non_fonctionnelles.md) · [Matrice de traçabilité](SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/05_matrice_tracabilite.md) · [Opérations par rôle](SQCN-SRI-2026-5126-01_Dossier_Analyse/02_exigences/06_matrice_operations_par_role.md) |
| Architecture de la solution (modules cibles, C4, MCD, séquences, BPMN, déploiement, DevSecOps, HL7, sécurité) | [Architecture de la solution](SQCN-SRI-2026-5126-01_Dossier_Analyse/03_architecture/01_architecture_solution.md) |
| Feuille de route et questions au client | [Feuille de route](SQCN-SRI-2026-5126-01_Dossier_Analyse/04_roadmap/01_roadmap.md) · [Questions Q-01 à Q-08](SQCN-SRI-2026-5126-01_Dossier_Analyse/06_questions_client/01_questions_ouvertes.md) |

## La solution : code, décisions, normes

| Besoin | Document |
|---|---|
| Architecture logicielle du code (modules livrés et à bâtir, paquets, règles exécutables, contrat d'API, portes) | [architecture/02-architecture-logicielle.md](architecture/02-architecture-logicielle.md) |
| Où va chaque classe | [architecture/06-guide-ddd-clean-cqrs.md](architecture/06-guide-ddd-clean-cqrs.md) |
| Design, UX et accessibilité (WCAG 2.2 AA, SGQRI 008 3.0) | [architecture/03-design-ux-accessibilite.md](architecture/03-design-ux-accessibilite.md) |
| **Maquettes de la solution** (une fiche et des vues SVG par écran, matrice EF → écrans, écarts avec les écrans livrés) | [maquettes/README.md](maquettes/README.md) |
| Normes de développement | [normes/04-normes-de-developpement.md](normes/04-normes-de-developpement.md) |
| Décisions d'architecture (ADR) | [adr/](adr/README.md) |
| **Conformité réglementaire** (circulaire 2011-021, guide A.P.E.S. 2021 : critères, seuils versionnés, écarts) | [analyse-metier/02-conformite-circulaire-2011-021-apes-2021.md](analyse-metier/02-conformite-circulaire-2011-021-apes-2021.md) |
| Vocabulaire | [glossaire.md](glossaire.md) |
| Contrat d'API | [api/openapi.json](api/openapi.json) |

## Exploiter, éprouver, mesurer

| Besoin | Document |
|---|---|
| Reprendre le travail (état courant, prochaines étapes) | [REPRISE-SESSION.md](REPRISE-SESSION.md) |
| **Se connecter à l'application en local** (utilisateurs de démonstration, session, dépannage) | [connexion-demonstration.md](connexion-demonstration.md) |
| Fournisseur d'identité OIDC | [securite/oidc.md](securite/oidc.md) |
| Tests de pénétration (rapport hérité du socle, matrice de couverture, projet `pentest/`) | [securite/rapport-tests-penetration.md](securite/rapport-tests-penetration.md) · [matrice](securite/matrice-couverture-tests-penetration.md) · [`pentest/`](../pentest/README.md) |
| Performance (SLI, SLO, SLA ; projet JMeter) | [performance/sli-slo-sla.md](performance/sli-slo-sla.md) · [`perf/`](../perf/README.md) |
| Surveillance préventive (règles Prometheus) | [exploitation/surveillance-preventive.md](exploitation/surveillance-preventive.md) |
