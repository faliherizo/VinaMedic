package ca.vinaitsolution.vinamedic.identite.infrastructure;

import ca.vinaitsolution.vinamedic.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.ParametresConnexionLocaleRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinamedic.identite.doublure.ConnexionLocaleContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.CourrielCompte;
import ca.vinaitsolution.vinamedic.identite.doublure.IdentiteFabrique;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat des ports de la connexion locale contre PostgreSQL réel, rôle applicatif soumis à la RLS (ADR 0009, ADR 0039). */
class ConnexionLocaleAdaptateursTest extends IntegrationPostgres implements ConnexionLocaleContrat {

    @Autowired
    private ParametresConnexionLocaleRepository parametres;
    @Autowired
    private CompteLocalRepository comptes;
    @Autowired
    private LienReinitialisationRepository liens;
    @Autowired
    private UtilisateurRepository utilisateurs;

    @Override
    public ParametresConnexionLocaleRepository parametres() {
        return parametres;
    }

    @Override
    public CompteLocalRepository comptes() {
        return comptes;
    }

    @Override
    public LienReinitialisationRepository liens() {
        return liens;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Test
    void doitTenirAJourLaDateDeModificationDuCompte() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "modifie-" + UUID.randomUUID());
        utilisateurs.ajouter(utilisateur);
        CompteLocal compte = CompteLocal.ouvrir(utilisateur, new CourrielCompte("m@cisss.qc.ca"));
        comptes.enregistrer(compte);
        proprietaire().sql("UPDATE identite.compte_local SET modifie_le = '2000-01-01T00:00:00Z' WHERE utilisateur_id = :u")
                .param("u", utilisateur.id().valeur()).update();
        compte.changerCourriel(new CourrielCompte("autre@cisss.qc.ca"));

        // Act
        comptes.enregistrer(compte);

        // Assert
        assertThat(proprietaire().sql("SELECT modifie_le > '2020-01-01T00:00:00Z' FROM identite.compte_local WHERE utilisateur_id = :u")
                .param("u", utilisateur.id().valeur()).query(Boolean.class).single()).isTrue();
    }
}
