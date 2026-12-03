package ca.vinaitsolution.vinamedic.intervention.application;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirSignatureNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DefinirSignatureNotesGestionnaire;
import ca.vinaitsolution.vinamedic.intervention.application.port.CertificatsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CertificatVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CertificatInvalide;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieDepotDossier;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.doublure.NotesMemoire;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Choix de la stratégie de signature (VM-13d, ADR 0061) : la plateforme toujours, l'établissement seulement si un certificat est déclaré
 * pour le tenant ; une stratégie inconnue est refusée sur son champ ; les autres paramètres du tenant sont conservés.
 */
class SignatureNotesGestionnaireTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID TYPE_NAM = UUID.randomUUID();
    private static final CertificatVue CERTIFICAT = new CertificatVue("CN=CISSS", "CN=AC", Instant.parse("2026-01-01T00:00:00Z"),
            Instant.parse("2027-01-01T00:00:00Z"), "0123456789abcdef0123456789abcdef");

    private final NotesMemoire parametres = new NotesMemoire();
    private final CertificatsEtablissement avecCertificat = locataire -> Optional.of(CERTIFICAT);
    private final CertificatsEtablissement sansCertificat = locataire -> Optional.empty();

    @Test
    void doitChoisirLeCachetDeLEtablissementEnConservantLesAutresParametres() {
        // Arrange
        parametres.enregistrer(LOCATAIRE, new ParametresNotes(Optional.of(TYPE_NAM)));

        // Act
        new DefinirSignatureNotesGestionnaire(parametres, avecCertificat).traiter(new DefinirSignatureNotesCommande(LOCATAIRE,
                "ETABLISSEMENT"));

        // Assert
        assertThat(parametres.lire(LOCATAIRE)).isEqualTo(new ParametresNotes(Optional.of(TYPE_NAM), ParametresNotes.Depot.AUCUN,
                StrategieSignature.ETABLISSEMENT));
    }

    @Test
    void doitRevenirALaPlateformeSansCertificat() {
        // Arrange
        parametres.enregistrer(LOCATAIRE, ParametresNotes.AUCUN.avecSignature(StrategieSignature.ETABLISSEMENT));

        // Act
        new DefinirSignatureNotesGestionnaire(parametres, sansCertificat).traiter(new DefinirSignatureNotesCommande(LOCATAIRE,
                "PLATEFORME"));

        // Assert
        assertThat(parametres.lire(LOCATAIRE).signature()).isEqualTo(StrategieSignature.PLATEFORME);
    }

    @Test
    void doitRefuserLEtablissementSansCertificatDeclare() {
        // Arrange
        DefinirSignatureNotesGestionnaire gestionnaire = new DefinirSignatureNotesGestionnaire(parametres, sansCertificat);

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new DefinirSignatureNotesCommande(LOCATAIRE, "ETABLISSEMENT")))
                .isInstanceOf(CertificatInvalide.class).hasMessage(CertificatInvalide.CODE);
    }

    @Test
    void doitRefuserUneStrategieInconnueSurSonChamp() {
        // Arrange
        DefinirSignatureNotesGestionnaire gestionnaire = new DefinirSignatureNotesGestionnaire(parametres, avecCertificat);

        // Act & Assert
        assertThatThrownBy(() -> gestionnaire.traiter(new DefinirSignatureNotesCommande(LOCATAIRE, "CARTE_A_PUCE")))
                .isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).containsExactly(
                        new ErreurChamp("strategieSignature", DefinirSignatureNotesGestionnaire.STRATEGIE_INCONNUE)));
    }

    @Test
    void doitConserverLaStrategieDeSignatureQuandLeDepotOuLeTypeChangent() {
        // Arrange
        ParametresNotes etablissement = ParametresNotes.AUCUN.avecSignature(StrategieSignature.ETABLISSEMENT);
        ParametresNotes.Depot recuperation = new ParametresNotes.Depot(StrategieDepotDossier.RECUPERATION, Optional.empty());

        // Act
        ParametresNotes modifies = etablissement.avecDepot(recuperation).avecTypeAssuranceMaladie(Optional.of(TYPE_NAM));

        // Assert
        assertThat(modifies).isEqualTo(new ParametresNotes(Optional.of(TYPE_NAM), recuperation, StrategieSignature.ETABLISSEMENT));
    }
}
