package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.CodesLocataires;
import ca.vinaitsolution.vinamedic.identite.application.commande.EmettreLienReinitialisationCommande;
import ca.vinaitsolution.vinamedic.identite.application.commande.OuvrirCompteLocalCommande;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.ConnexionLocaleInactive;
import ca.vinaitsolution.vinamedic.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CodeOrganisation;

/**
 * L'administrateur des accès ouvre le compte local d'un utilisateur (DV-4.3 « gestion interne par l'administrateur », VM-02 CA-8) :
 * l'adresse est enregistrée et un lien de définition du mot de passe y part ; le mot de passe n'est jamais connu de l'administrateur.
 * Rouvrir un compte existant remplace l'adresse et renvoie un lien, sans toucher au mot de passe actuel.
 */
public class OuvrirCompteLocalGestionnaire {

    private final ParametresConnexionLocaleRepository parametres;
    private final UtilisateurRepository utilisateurs;
    private final CompteLocalRepository comptes;
    private final Emission emission;

    /** Émission du lien et code public du tenant (destination du lien). */
    public record Emission(EmettreLienReinitialisationGestionnaire emettre, CodesLocataires codes) {
    }

    public OuvrirCompteLocalGestionnaire(ParametresConnexionLocaleRepository parametres, UtilisateurRepository utilisateurs,
                                         CompteLocalRepository comptes, Emission emission) {
        this.parametres = parametres;
        this.utilisateurs = utilisateurs;
        this.comptes = comptes;
        this.emission = emission;
    }

    @ModificationConfiguration(domaine = "identite.compte-local.ouvrir", objet = "utilisateur")
    public void traiter(OuvrirCompteLocalCommande commande) {
        ParametresConnexionLocale actifs = parametres.charger(commande.locataire()).filter(ParametresConnexionLocale::estActive)
                .orElseThrow(ConnexionLocaleInactive::new);
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        CompteLocal compte = comptes.chargerPourModification(commande.locataire(), utilisateur.id())
                .orElseGet(() -> CompteLocal.ouvrir(utilisateur, commande.courriel()));
        compte.changerCourriel(commande.courriel());
        comptes.enregistrer(compte);
        CodeOrganisation organisation = new CodeOrganisation(emission.codes().codeDe(commande.locataire())
                .orElseThrow(ConnexionLocaleInactive::new));
        emission.emettre().traiter(new EmettreLienReinitialisationCommande(organisation, compte, actifs.validiteLien()));
    }
}
