package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.commande.DemanderReinitialisationCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.EmettreLienReinitialisationCommande;
import ca.vinaitsolution.vinamedic.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.service.RechercheCompteLocal.CompteTrouve;

/**
 * « Mot de passe oublié » (DV-4.7, VM-02 CA-5) : un lien part seulement vers un compte local d'un utilisateur actif, dans un tenant où
 * la connexion locale est active, et pas plus d'une fois par minute ; dans tous les cas la demande se termine normalement, sans rien
 * révéler.
 */
public class DemanderReinitialisationGestionnaire {

    private final CodesLocataires codes;
    private final RechercheCompteLocal recherche;
    private final LienReinitialisationRepository liens;
    private final Emission emission;

    /** Émission du lien et horloge. */
    public record Emission(EmettreLienReinitialisationGestionnaire emettre, Horloge horloge) {
    }

    public DemanderReinitialisationGestionnaire(CodesLocataires codes, RechercheCompteLocal recherche, LienReinitialisationRepository liens,
                                                Emission emission) {
        this.codes = codes;
        this.recherche = recherche;
        this.liens = liens;
        this.emission = emission;
    }

    public void traiter(DemanderReinitialisationCommande commande) {
        codes.actifParCode(commande.organisation().valeur())
                .ifPresent(locataire -> recherche.rechercher(locataire, commande.identifiant())
                        .filter(trouve -> !aUnLienRecent(locataire, trouve))
                        .ifPresent(trouve -> emission.emettre().traiter(new EmettreLienReinitialisationCommande(commande.organisation(),
                                trouve.compte(), trouve.parametres().validiteLien()))));
    }

    private boolean aUnLienRecent(LocataireId locataire, CompteTrouve trouve) {
        return liens.duCompte(locataire, trouve.utilisateur().id()).filter(lien -> lien.estRecent(emission.horloge().maintenant()))
                .isPresent();
    }
}
