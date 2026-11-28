package ca.vinaitsolution.vinamedic.identite.api.dto;

/** Premier code de l'application d'authentification (jamais dans {@code toString()}). */
public record ConfirmationEnrolementDemande(String code) {

    @Override
    public String toString() {
        return "ConfirmationEnrolementDemande[code=***]";
    }
}
