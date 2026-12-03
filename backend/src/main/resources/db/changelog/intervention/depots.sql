--liquibase formatted sql

--changeset vinamedic:intervention:vm13c-001-depots
-- VM-13c (ADR 0060) : dépôt des notes signées au dossier de l'usager. Stratégie du tenant (AUCUN, HL7_MDM, RECUPERATION) et
-- destination du moteur d'interface dans les paramètres des notes ; boîte d'envoi des dépôts : une ligne par version signée,
-- stratégie figée à la création, statut, tentatives (≤ 5), motif codé (aucune donnée du message), identifiant de l'accusé. Aucun
-- renseignement de santé dans cette table : le PDF est rendu à l'envoi depuis la note.
ALTER TABLE intervention.parametres_notes ADD COLUMN strategie_depot VARCHAR(20) NOT NULL DEFAULT 'AUCUN';
ALTER TABLE intervention.parametres_notes ADD COLUMN destination_hote VARCHAR(253);
ALTER TABLE intervention.parametres_notes ADD COLUMN destination_port INTEGER;
ALTER TABLE intervention.parametres_notes ADD COLUMN destination_tls BOOLEAN NOT NULL DEFAULT false;
ALTER TABLE intervention.parametres_notes ADD CONSTRAINT parametres_notes_depot_ck CHECK (
    strategie_depot IN ('AUCUN', 'HL7_MDM', 'RECUPERATION')
    AND (strategie_depot = 'HL7_MDM') = (destination_hote IS NOT NULL AND destination_port BETWEEN 1 AND 65535));
CREATE TABLE intervention.depot_note (
    locataire_id    UUID        NOT NULL,
    id              UUID        NOT NULL,
    note_id         UUID        NOT NULL,
    version_deposee INTEGER     NOT NULL,
    version_remplacee INTEGER,
    strategie       VARCHAR(20) NOT NULL CONSTRAINT depot_note_strategie_ck CHECK (strategie IN ('HL7_MDM', 'RECUPERATION')),
    statut          VARCHAR(20) NOT NULL CONSTRAINT depot_note_statut_ck CHECK (statut IN ('EN_ATTENTE', 'DEPOSE', 'ECHEC')),
    tentatives      INTEGER     NOT NULL CONSTRAINT depot_note_tentatives_ck CHECK (tentatives BETWEEN 0 AND 5),
    motif           VARCHAR(40),
    controle        VARCHAR(40),
    cree_le         TIMESTAMPTZ NOT NULL,
    traite_le       TIMESTAMPTZ,
    CONSTRAINT depot_note_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT depot_note_version_uk UNIQUE (locataire_id, note_id, version_deposee),
    CONSTRAINT depot_note_note_fk FOREIGN KEY (locataire_id, note_id) REFERENCES intervention.note (locataire_id, id),
    CONSTRAINT depot_note_versions_ck CHECK (version_deposee >= 1
        AND (version_remplacee IS NULL OR version_remplacee BETWEEN 1 AND version_deposee - 1))
);
CREATE INDEX depot_note_attente_ix ON intervention.depot_note (locataire_id, cree_le) WHERE statut = 'EN_ATTENTE';
ALTER TABLE intervention.depot_note ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.depot_note FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.depot_note
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Ce qui identifie un dépôt ne change pas : seul son suivi se met à jour, sous verrou de ligne ; jamais supprimé (piste du dépôt).
GRANT SELECT, INSERT ON intervention.depot_note TO ${role_application};
GRANT UPDATE (statut, tentatives, motif, controle, traite_le) ON intervention.depot_note TO ${role_application};
--rollback DROP TABLE intervention.depot_note;
--rollback ALTER TABLE intervention.parametres_notes DROP CONSTRAINT parametres_notes_depot_ck;
--rollback ALTER TABLE intervention.parametres_notes DROP COLUMN destination_tls;
--rollback ALTER TABLE intervention.parametres_notes DROP COLUMN destination_port;
--rollback ALTER TABLE intervention.parametres_notes DROP COLUMN destination_hote;
--rollback ALTER TABLE intervention.parametres_notes DROP COLUMN strategie_depot;
