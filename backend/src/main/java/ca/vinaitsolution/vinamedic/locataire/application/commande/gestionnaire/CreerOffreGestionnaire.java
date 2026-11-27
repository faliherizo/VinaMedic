package ca.vinaitsolution.vinamedic.locataire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.locataire.application.commande.CreerOffreCommande;
import ca.vinaitsolution.vinamedic.locataire.application.validator.OffreValidator;
import ca.vinaitsolution.vinamedic.locataire.domaine.entite.Offre;
import ca.vinaitsolution.vinamedic.locataire.domaine.port.OffreRepository;
import ca.vinaitsolution.vinamedic.locataire.domaine.valeur.OffreId;

/** Ajoute une offre au catalogue de la plateforme (MT-10 b, CA-1) ; l'unicité du code est garantie par la base. */
public class CreerOffreGestionnaire {

    private final OffreValidator validator;
    private final OffreRepository offres;
    private final GenerateurIdentifiant generateur;

    public CreerOffreGestionnaire(OffreValidator validator, OffreRepository offres, GenerateurIdentifiant generateur) {
        this.validator = validator;
        this.offres = offres;
        this.generateur = generateur;
    }

    public OffreId traiter(CreerOffreCommande commande) {
        OffreValidator.OffreValidee validee = validator.valider(commande);
        Offre offre = new Offre(new OffreId(generateur.nouveau()), validee.code(), validee.definition());
        offres.ajouter(offre);
        return offre.id();
    }
}
