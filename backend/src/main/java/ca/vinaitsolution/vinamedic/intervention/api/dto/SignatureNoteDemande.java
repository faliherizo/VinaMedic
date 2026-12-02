package ca.vinaitsolution.vinamedic.intervention.api.dto;

/** Signature : mot de passe ressaisi (ré-authentification, ADR 0054) ; jamais journalisé. */
public record SignatureNoteDemande(String motDePasse) {

    @Override
    public String toString() {
        return "SignatureNoteDemande[***]";
    }
}
