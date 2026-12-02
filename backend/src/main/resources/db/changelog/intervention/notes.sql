--liquibase formatted sql

--changeset vinamedic:intervention:vm13-001-notes
-- VM-13 : modèles de note, notes évolutives, leurs versions et signatures en ajout seul, paramètres des notes (EF-14, EF-15,
-- EF-16 ; ADR 0054). Aucun type de document versionné ici (ADR 0005) : ce sont des valeurs du catalogue que le tenant désigne
-- (intervention.types-documents). Le corps des modèles et le contenu des notes sont des données du tenant, bornés à 8 000
-- caractères.
CREATE TABLE intervention.modele_note (
    locataire_id  UUID          NOT NULL,
    id            UUID          NOT NULL,
    code          VARCHAR(40)   NOT NULL,
    libelles      JSONB         NOT NULL,
    type_document VARCHAR(40)   NOT NULL,
    corps         VARCHAR(8000) NOT NULL,
    est_actif     BOOLEAN       NOT NULL,
    version       BIGINT        NOT NULL DEFAULT 0,
    modifie_par   VARCHAR(200),
    modifie_le    TIMESTAMPTZ   NOT NULL,
    CONSTRAINT modele_note_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT modele_note_code_uk UNIQUE (locataire_id, code)
);
CREATE TABLE intervention.note (
    locataire_id    UUID         NOT NULL,
    id              UUID         NOT NULL,
    intervention_id UUID         NOT NULL,
    patient_id      UUID         NOT NULL,
    modele_id       UUID         NOT NULL,
    type_document   VARCHAR(40)  NOT NULL,
    versions        INTEGER      NOT NULL CONSTRAINT note_versions_ck CHECK (versions BETWEEN 1 AND 50),
    cree_le         TIMESTAMPTZ  NOT NULL,
    version         BIGINT       NOT NULL DEFAULT 0,
    modifie_par     VARCHAR(200),
    modifie_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT note_pk PRIMARY KEY (locataire_id, id),
    CONSTRAINT note_intervention_fk FOREIGN KEY (locataire_id, intervention_id)
        REFERENCES intervention.intervention (locataire_id, id),
    CONSTRAINT note_modele_fk FOREIGN KEY (locataire_id, modele_id) REFERENCES intervention.modele_note (locataire_id, id)
);
CREATE INDEX note_intervention_ix ON intervention.note (locataire_id, intervention_id, cree_le DESC, id);
CREATE INDEX note_modele_ix ON intervention.note (locataire_id, modele_id);
CREATE TABLE intervention.version_note (
    locataire_id UUID          NOT NULL,
    note_id      UUID          NOT NULL,
    no           INTEGER       NOT NULL CONSTRAINT version_note_no_ck CHECK (no BETWEEN 1 AND 50),
    contenu      VARCHAR(8000) NOT NULL,
    redigee_par  VARCHAR(200)  NOT NULL,
    redigee_le   TIMESTAMPTZ   NOT NULL,
    CONSTRAINT version_note_pk PRIMARY KEY (locataire_id, note_id, no),
    CONSTRAINT version_note_note_fk FOREIGN KEY (locataire_id, note_id) REFERENCES intervention.note (locataire_id, id)
);
CREATE TABLE intervention.signature_note (
    locataire_id UUID         NOT NULL,
    note_id      UUID         NOT NULL,
    version_no   INTEGER      NOT NULL,
    signataire   VARCHAR(200) NOT NULL,
    signee_le    TIMESTAMPTZ  NOT NULL,
    empreinte    CHAR(64)     NOT NULL CONSTRAINT signature_note_empreinte_ck CHECK (empreinte ~ '^[0-9a-f]{64}$'),
    sceau        VARCHAR(200) NOT NULL,
    algorithme   VARCHAR(20)  NOT NULL,
    cle          VARCHAR(32)  NOT NULL,
    CONSTRAINT signature_note_pk PRIMARY KEY (locataire_id, note_id, version_no),
    CONSTRAINT signature_note_version_fk FOREIGN KEY (locataire_id, note_id, version_no)
        REFERENCES intervention.version_note (locataire_id, note_id, no)
);
CREATE TABLE intervention.parametres_notes (
    locataire_id           UUID NOT NULL,
    type_assurance_maladie UUID,
    CONSTRAINT parametres_notes_pk PRIMARY KEY (locataire_id)
);
--rollback DROP TABLE intervention.parametres_notes;
--rollback DROP TABLE intervention.signature_note;
--rollback DROP TABLE intervention.version_note;
--rollback DROP TABLE intervention.note;
--rollback DROP TABLE intervention.modele_note;

--changeset vinamedic:intervention:vm13-002-isolation
ALTER TABLE intervention.modele_note ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.modele_note FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.modele_note
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE intervention.note ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.note FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.note
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE intervention.version_note ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.version_note FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.version_note
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE intervention.signature_note ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.signature_note FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.signature_note
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
ALTER TABLE intervention.parametres_notes ENABLE ROW LEVEL SECURITY;
ALTER TABLE intervention.parametres_notes FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON intervention.parametres_notes
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
-- Le code d'un modèle ne change pas ; l'intervention, l'usager, le modèle et le type de document d'une note non plus : seules la
-- définition du modèle, et la révision et le compte de versions de la note, se mettent à jour.
GRANT SELECT, INSERT ON intervention.modele_note TO ${role_application};
GRANT UPDATE (libelles, type_document, corps, est_actif, version, modifie_par, modifie_le)
    ON intervention.modele_note TO ${role_application};
GRANT SELECT, INSERT ON intervention.note TO ${role_application};
GRANT UPDATE (versions, version, modifie_par, modifie_le) ON intervention.note TO ${role_application};
GRANT SELECT, INSERT ON intervention.version_note TO ${role_application};
GRANT SELECT, INSERT ON intervention.signature_note TO ${role_application};
GRANT SELECT, INSERT, UPDATE ON intervention.parametres_notes TO ${role_application};
--rollback REVOKE ALL ON intervention.modele_note, intervention.note, intervention.version_note, intervention.signature_note,
--rollback     intervention.parametres_notes FROM ${role_application};

--changeset vinamedic:intervention:vm13-003-ajout-seul splitStatements:false
-- Défense en profondeur (ADR 0041, ADR 0054) : une version ou une signature de note ne se modifie ni ne se supprime, une note ne
-- se supprime pas, rien ne se tronque — hors portée « plateforme » et hors archivage de rétention des interventions
-- (app.archivage = 'INTERVENTIONS'), comme l'historique des interventions. La vérification de la signature (empreinte, sceau)
-- détecte en outre toute altération faite en contournant ces déclencheurs.
CREATE FUNCTION intervention.refuser_reecriture_note() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    IF TG_OP = 'INSERT' OR current_setting('app.portee', true) = 'plateforme'
            OR (TG_OP = 'DELETE' AND current_setting('app.archivage', true) = 'INTERVENTIONS') THEN
        IF TG_OP = 'DELETE' THEN
            RETURN OLD;
        END IF;
        RETURN NEW;
    END IF;
    RAISE EXCEPTION 'intervention : note en ajout seul (% refusé sur %)', TG_OP, TG_TABLE_NAME USING ERRCODE = '42501';
END;
$$;
CREATE TRIGGER version_note_ajout_seul BEFORE UPDATE OR DELETE ON intervention.version_note
    FOR EACH ROW EXECUTE FUNCTION intervention.refuser_reecriture_note();
CREATE TRIGGER signature_note_ajout_seul BEFORE UPDATE OR DELETE ON intervention.signature_note
    FOR EACH ROW EXECUTE FUNCTION intervention.refuser_reecriture_note();
CREATE TRIGGER note_sans_suppression BEFORE DELETE ON intervention.note
    FOR EACH ROW EXECUTE FUNCTION intervention.refuser_reecriture_note();
CREATE TRIGGER version_note_sans_troncature BEFORE TRUNCATE ON intervention.version_note
    FOR EACH STATEMENT EXECUTE FUNCTION intervention.refuser_troncature();
CREATE TRIGGER signature_note_sans_troncature BEFORE TRUNCATE ON intervention.signature_note
    FOR EACH STATEMENT EXECUTE FUNCTION intervention.refuser_troncature();
CREATE TRIGGER note_sans_troncature BEFORE TRUNCATE ON intervention.note
    FOR EACH STATEMENT EXECUTE FUNCTION intervention.refuser_troncature();
--rollback DROP TRIGGER note_sans_troncature ON intervention.note;
--rollback DROP TRIGGER signature_note_sans_troncature ON intervention.signature_note;
--rollback DROP TRIGGER version_note_sans_troncature ON intervention.version_note;
--rollback DROP TRIGGER note_sans_suppression ON intervention.note;
--rollback DROP TRIGGER signature_note_ajout_seul ON intervention.signature_note;
--rollback DROP TRIGGER version_note_ajout_seul ON intervention.version_note;
--rollback DROP FUNCTION intervention.refuser_reecriture_note();
