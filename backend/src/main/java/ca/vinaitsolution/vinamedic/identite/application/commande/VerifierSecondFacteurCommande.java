package ca.vinaitsolution.vinamedic.identite.application.commande;

import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeVerification;

import java.util.Objects;
import java.util.Optional;

/** Code du second facteur relevant le défi remis après le mot de passe (ADR 0045). Jamais journalisée (porte un secret). */
public record VerifierSecondFacteurCommande(CodeOrganisation organisation, String defi, CodeVerification code,
                                            Optional<AdresseReseau> origine) {

    public VerifierSecondFacteurCommande {
        Objects.requireNonNull(organisation, "organisation");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(origine, "origine");
    }

    @Override
    public String toString() {
        return "VerifierSecondFacteurCommande[organisation=" + organisation.valeur() + ", defi=***, code=***]";
    }
}
