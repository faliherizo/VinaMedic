package ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.infrastructure.jeton.AuthentificationCourante;
import org.springframework.stereotype.Component;

/** L'acteur est le sujet ({@code sub}) du jeton : identifiant stable du fournisseur d'identité, sans renseignement personnel. */
@Component
public class ContexteUtilisateurJetonAdaptateur implements ContexteUtilisateur {

    @Override
    public Acteur acteur() {
        return new Acteur(AuthentificationCourante.jeton().getSubject());
    }
}
