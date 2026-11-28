--liquibase formatted sql

--changeset vinamedic:integration:004-quarantaine
-- VM-04 (EF-21, ADR 0042) : contenu d'un message en exception, conservé CHIFFRÉ (AES-256-GCM, clé dérivée par tenant) pour son
-- rejeu après correction, puis effacé dès que le message est traité. La trace (integration.message) reste sans contenu
-- (ENF-021) ; la purge de la trace (rétention) emporte le contenu (ON DELETE CASCADE).
CREATE TABLE integration.quarantaine (
    locataire_id    UUID        NOT NULL,
    message_id      UUID        NOT NULL,
    contenu_chiffre TEXT        NOT NULL,
    conserve_le     TIMESTAMPTZ NOT NULL,
    CONSTRAINT quarantaine_pk PRIMARY KEY (locataire_id, message_id),
    CONSTRAINT quarantaine_message_fk FOREIGN KEY (locataire_id, message_id)
        REFERENCES integration.message (locataire_id, id) ON DELETE CASCADE
);
ALTER TABLE integration.quarantaine ENABLE ROW LEVEL SECURITY;
ALTER TABLE integration.quarantaine FORCE ROW LEVEL SECURITY;
CREATE POLICY isolation_locataire ON integration.quarantaine
    USING (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid)
    WITH CHECK (locataire_id = NULLIF(current_setting('app.locataire_id', true), '')::uuid);
GRANT SELECT, INSERT, UPDATE, DELETE ON integration.quarantaine TO ${role_application};
--rollback REVOKE ALL ON integration.quarantaine FROM ${role_application};
--rollback DROP TABLE integration.quarantaine;
