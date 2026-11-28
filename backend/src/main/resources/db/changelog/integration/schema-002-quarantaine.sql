--liquibase formatted sql

--changeset vinamedic:integration:004-quarantaine
-- VM-04 (EF-21, ADR 0042) : contenu d'un message en exception, conservé CHIFFRÉ (AES-256-GCM, clé dérivée par tenant) pour son
-- rejeu après correction, puis effacé dès que le message est traité. La trace (integration.message) reste sans contenu
-- (ENF-21, journalisation sans renseignement de santé ; ENF-08, chiffrement au repos) ; la purge de la trace (rétention,
-- catégorie QUARANTAINE_MESSAGES) emporte le contenu (ON DELETE CASCADE).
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

--changeset vinamedic:integration:005-trace-reservee
-- VM-04 (ENF-07, séquence S1) : la trace d'un message est réservée (statut RECU) en tête de l'unité de travail qui l'applique ;
-- une réception concurrente du même MSH-10 attend sa fin et devient un doublon. RECU n'est jamais validé : l'issue le remplace
-- dans la même transaction.
ALTER TABLE integration.message DROP CONSTRAINT message_statut_ck;
ALTER TABLE integration.message ADD CONSTRAINT message_statut_ck
    CHECK (statut IN ('RECU', 'TRAITE', 'SANS_EFFET', 'EXCEPTION'));
--rollback ALTER TABLE integration.message DROP CONSTRAINT message_statut_ck;
--rollback ALTER TABLE integration.message ADD CONSTRAINT message_statut_ck CHECK (statut IN ('TRAITE', 'SANS_EFFET', 'EXCEPTION'));
