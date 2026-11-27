package ca.vinaitsolution.vinamedic.integration.application.commande;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

/** Message HL7 v2 reçu par le connecteur de ce code ; le contenu n'est jamais journalisé ni conservé. */
public record RecevoirMessageCommande(LocataireId locataire, String codeConnecteur, String contenu) {

    @Override
    public String toString() {
        return "RecevoirMessageCommande[codeConnecteur=" + codeConnecteur + ", contenu=***]";
    }
}
