package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinamedic.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;

/**
 * Déconnexion côté serveur (ASVS V7.4.1) : la génération du compte avance, ce qui refuse dès la requête suivante tout jeton émis avant,
 * sur tous les appareils de la personne. Sans compte local (session d'un fournisseur d'identité), rien à fermer ici.
 */
public class FermerSessionsLocalesGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final CompteLocalRepository comptes;
    private final UniteDeTravail unite;

    public FermerSessionsLocalesGestionnaire(UtilisateurRepository utilisateurs, CompteLocalRepository comptes, UniteDeTravail unite) {
        this.utilisateurs = utilisateurs;
        this.comptes = comptes;
        this.unite = unite;
    }

    public void traiter(SessionLocaleCommande commande) {
        unite.executer(() -> {
            utilisateurs.parSujet(commande.locataire(), commande.sujet())
                    .flatMap(utilisateur -> comptes.chargerPourModification(commande.locataire(), utilisateur.id()))
                    .ifPresent(this::revoquer);
            return null;
        });
    }

    private void revoquer(CompteLocal compte) {
        compte.revoquerSessions();
        comptes.enregistrer(compte);
    }
}
