package ca.vinaitsolution.vinamedic.integration.api.dto;

/** Lot de migration : contenu du fichier de messages HL7 (ST-10) ; jamais journalisé ni conservé. */
public record LotMigrationDemande(String contenu) {

    @Override
    public String toString() {
        return "LotMigrationDemande[contenu=***]";
    }
}
