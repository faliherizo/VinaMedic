package ca.vinaitsolution.vinamedic.integration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Lot de migration (messages HL7) rejoué par le connecteur de ce code (ST-10) ; le contenu n'est jamais journalisé ni conservé. */
public record ChargerLotMigrationCommande(LocataireId locataire, String codeConnecteur, String contenu) {

    @Override
    public String toString() {
        return "ChargerLotMigrationCommande[codeConnecteur=" + codeConnecteur + ", contenu=***]";
    }
}
