package ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.AuthentificationCourante;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.RevendicationsJeton;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Le tenant vient de la revendication du jeton, déjà contrôlée par {@code ValidateurLocataire} à la validation. */
@Component
public class ContexteLocataireJetonAdaptateur implements ContexteLocataire {

    @Override
    public LocataireId locataireId() {
        String locataire = AuthentificationCourante.jeton().getClaimAsString(RevendicationsJeton.LOCATAIRE);
        return new LocataireId(UUID.fromString(locataire));
    }
}
