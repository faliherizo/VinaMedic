package ca.vinaitsolution.vinamedic.integration.domaine.exception;

/**
 * Identifiant de l'administration chez la source invalide (VM-04b) : rang RXA-2 non numérique (type HL7 NM) ou clé ORC-3.1 + « - » +
 * RXA-2 plus longue que la colonne qui la conserve. Un rejeu du même contenu échouerait toujours : non rejouable depuis l'écran.
 */
public class IdentifiantSourceInvalide extends RefusDuContenu {

    public static final String CODE = "integration.pharmacie.identifiant-source-invalide";

    public IdentifiantSourceInvalide() {
        super(CODE);
    }
}
