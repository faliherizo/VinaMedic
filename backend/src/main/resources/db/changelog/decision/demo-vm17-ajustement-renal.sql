--liquibase formatted sql

--changeset vinamedic:decision:demo-vm17-ajustement-renal context:demo
-- VM-17 (EF-10) : règle de démonstration « Ajustement rénal à revoir » — pipéracilline-tazobactam ou vancomycine en cours alors que
-- la dernière créatinine des 3 derniers jours atteint 120 µmol/L (analyse désignée par son code CREAT dans le catalogue des analyses
-- suivies de démonstration). Seuil, molécules et analyse sont des données de la règle (ADR 0005) ; à valider par le tenant.
SELECT set_config('app.portee', 'plateforme', true);
SELECT set_config('app.locataire_id', '0f3c2b1a-0000-4000-8000-00000000d3a0', true);
INSERT INTO decision.regle (locataire_id, id, code, libelle_fr, libelle_en, version, modifie_par, modifie_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b5', 'AJUSTEMENT-RENAL',
        'Ajustement rénal à revoir', 'Renal adjustment to review', 1, 'approbateur-surveillance', TIMESTAMPTZ '2026-01-02 09:00:00-05');
INSERT INTO decision.version_regle (locataire_id, regle_id, numero, strategie, parametres, priorite_code, effet_du, suggestion_fr,
                                    suggestion_en, delai_rearmement_jours, est_active, redige_par, redige_le, statut, decide_par,
                                    decide_le)
VALUES ('0f3c2b1a-0000-4000-8000-00000000d3a0', '5d1e0a10-0000-4000-8000-0000000000b5', 1, 'AJUSTEMENT_RENAL',
        '{"molecules": "PIP-TAZO,VANCO", "analyse": "CREAT", "seuil": "120", "fenetreJours": "3"}'::jsonb, 'ELEVEE', DATE '2026-01-02',
        'Revoir la posologie selon la fonction rénale (créatinine au seuil).', 'Review the dosage for renal function (creatinine at threshold).',
        7, true, 'developpeur-local', TIMESTAMPTZ '2026-01-01 09:00:00-05', 'APPROUVEE', 'approbateur-surveillance',
        TIMESTAMPTZ '2026-01-02 09:00:00-05');
--rollback DELETE FROM decision.version_regle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND regle_id = '5d1e0a10-0000-4000-8000-0000000000b5';
--rollback DELETE FROM decision.regle WHERE locataire_id = '0f3c2b1a-0000-4000-8000-00000000d3a0' AND id = '5d1e0a10-0000-4000-8000-0000000000b5';
