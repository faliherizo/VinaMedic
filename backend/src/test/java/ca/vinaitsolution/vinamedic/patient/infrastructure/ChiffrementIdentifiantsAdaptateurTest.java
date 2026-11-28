package ca.vinaitsolution.vinamedic.patient.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.Empreinte;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.infrastructure.chiffrement.adaptateur.ChiffrementIdentifiantsAdaptateur;
import ca.vinaitsolution.vinamedic.commun.infrastructure.proprietes.ProprietesChiffrement;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

class ChiffrementIdentifiantsAdaptateurTest {

    private static final ProprietesChiffrement CLES = new ProprietesChiffrement(
            "dGVzdC1jbGUtbWFpdHJlc3NlLTMyLW9jdGV0cy0wMDA=", "dGVzdC1jbGUtZW1wcmVpbnRlLTMyLW9jdGV0cy0wMDA=");
    private static final TypeIdentifiantRef NAS = new TypeIdentifiantRef(UUID.randomUUID());
    private final ChiffrementIdentifiantsAdaptateur chiffrement = new ChiffrementIdentifiantsAdaptateur(CLES);
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    /** Non-régression de la dérivation (HKDF) : une empreinte déjà enregistrée en base doit rester retrouvable (VM-04b). */
    @Test
    void doitConserverLEmpreinteDeReferenceDUnIdentifiant() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-00000000d3a0"));
        TypeIdentifiantRef type = new TypeIdentifiantRef(UUID.fromString("7c3f1e8d-0000-4000-8000-0000000000a1"));

        // Act
        Empreinte empreinte = chiffrement.empreinte(tenant, type, "046454286");

        // Assert
        assertThat(empreinte.encodee()).isEqualTo("Vn/5ThcJAqTZGqxRP6lNwZ2HMcMELOyCwTMDGBdXF2Y=");
    }

    /**
     * Non-régression du chiffrement (VM-04b) : texte chiffré de référence produit par le code d'avant la factorisation de la
     * dérivation (commit b8ef1da) ; les valeurs déjà en base doivent rester lisibles.
     */
    @Test
    void doitDechiffrerUneValeurChiffreeAvantLaFactorisationDeLaDerivation() {
        // Arrange
        LocataireId tenant = new LocataireId(UUID.fromString("0f3c2b1a-0000-4000-8000-00000000d3a0"));
        TypeIdentifiantRef type = new TypeIdentifiantRef(UUID.fromString("7c3f1e8d-0000-4000-8000-0000000000a1"));
        ValeurChiffree reference = new ValeurChiffree("IcnfMRpCRoZLojfXYlllPzpJeE1NFIGCThDds+lwlOdjem+WVQ==");

        // Act
        String valeur = chiffrement.dechiffrer(tenant, type, reference);

        // Assert
        assertThat(valeur).isEqualTo("046454286");
    }

    @Test
    void doitDechiffrerCeQuIlAChiffre() {
        // Arrange
        ValeurChiffree chiffree = chiffrement.chiffrer(locataire, NAS, "046454286");

        // Act
        String valeur = chiffrement.dechiffrer(locataire, NAS, chiffree);

        // Assert
        assertThat(valeur).isEqualTo("046454286");
    }

    @Test
    void doitProduireUnChiffreDifferentAChaqueFois() {
        // Act
        ValeurChiffree premier = chiffrement.chiffrer(locataire, NAS, "046454286");

        // Assert
        assertThat(premier).isNotEqualTo(chiffrement.chiffrer(locataire, NAS, "046454286"));
    }

    @Test
    void doitRefuserDeDechiffrerPourUnAutreTenant() {
        // Arrange
        ValeurChiffree chiffree = chiffrement.chiffrer(locataire, NAS, "046454286");
        LocataireId autre = new LocataireId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement.dechiffrer(autre, NAS, chiffree));
    }

    @Test
    void doitRefuserDeDechiffrerSousUnAutreType() {
        // Arrange
        ValeurChiffree chiffree = chiffrement.chiffrer(locataire, NAS, "046454286");
        TypeIdentifiantRef autreType = new TypeIdentifiantRef(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> chiffrement.dechiffrer(locataire, autreType, chiffree));
    }

    @Test
    void doitCalculerUneEmpreinteStableDansLeTenant() {
        // Act
        Empreinte empreinte = chiffrement.empreinte(locataire, NAS, "046454286");

        // Assert
        assertThat(empreinte).isEqualTo(chiffrement.empreinte(locataire, NAS, "046454286"));
        assertThat(empreinte).isNotEqualTo(chiffrement.empreinte(new LocataireId(UUID.randomUUID()), NAS, "046454286"));
        assertThat(empreinte.encodee()).doesNotContain("046454286");
    }

    @Test
    void doitRefuserUneCleQuiNAPasTrenteDeuxOctets() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesChiffrement("Y291cnRl",
                "dGVzdC1jbGUtZW1wcmVpbnRlLTMyLW9jdGV0cy0wMDA="));
    }

    @Test
    void doitRefuserUneCleAbsente() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesChiffrement(
                "dGVzdC1jbGUtbWFpdHJlc3NlLTMyLW9jdGV0cy0wMDA=", null));
    }
}
