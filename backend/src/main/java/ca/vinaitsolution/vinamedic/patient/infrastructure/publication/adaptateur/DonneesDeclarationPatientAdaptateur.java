package ca.vinaitsolution.vinamedic.patient.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.application.port.DonneesDeclarationPatient;
import ca.vinaitsolution.vinamedic.patient.application.validator.SexeValidator;
import ca.vinaitsolution.vinamedic.patient.application.vue.DonneesDeclarationVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.DonneesDeclarationSql;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

/**
 * Données d'une déclaration externe (ST-07 c, A-15) : lues et déchiffrées au moment de l'envoi, sous la RLS du tenant, jamais
 * conservées. Le code du sexe est celui de la valeur du catalogue désigné.
 */
@Component
public class DonneesDeclarationPatientAdaptateur implements DonneesDeclarationPatient {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final ChiffrementIdentifiants chiffrement;
    private final Referentiel referentiel;

    /** Désignation du catalogue des sexes et valeurs de ce catalogue (module référentiel). */
    public record Referentiel(DesignationsCatalogues designations, ValeursCatalogue valeurs) {
    }

    public DonneesDeclarationPatientAdaptateur(JdbcClient jdbc, PorteeLocataire portee, ChiffrementIdentifiants chiffrement,
                                               Referentiel referentiel) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.chiffrement = chiffrement;
        this.referentiel = referentiel;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DonneesDeclarationVue> donnees(LocataireId locataire, String patientId, Optional<String> installationId) {
        portee.appliquer(locataire);
        UUID patient = UUID.fromString(patientId);
        Optional<UUID> installation = installationId.map(UUID::fromString);
        return jdbc.sql(DonneesDeclarationSql.PATIENT).param("locataire", locataire.valeur()).param("patient", patient)
                .query((ligne, rang) -> new Fiche(ligne.getObject("date_naissance", LocalDate.class),
                        Optional.ofNullable(ligne.getObject("sexe_id", UUID.class)))).optional()
                .map(fiche -> new DonneesDeclarationVue(installation.flatMap(lieu -> dossier(locataire, patient, lieu)), fiche.naissance(),
                        fiche.sexe().flatMap(sexe -> code(locataire, sexe))));
    }

    /** Date de naissance et valeur de sexe du patient. */
    private record Fiche(LocalDate naissance, Optional<UUID> sexe) {
    }

    private Optional<String> dossier(LocataireId locataire, UUID patient, UUID installation) {
        return jdbc.sql(DonneesDeclarationSql.DOSSIER).param("locataire", locataire.valeur()).param("patient", patient)
                .param("installation", installation)
                .query((ligne, rang) -> chiffrement.dechiffrer(locataire, new TypeIdentifiantRef(ligne.getObject("type_identifiant_id", UUID.class)),
                        new ValeurChiffree(Base64.getEncoder().encodeToString(ligne.getBytes("valeur_chiffree"))))).optional();
    }

    private Optional<String> code(LocataireId locataire, UUID sexe) {
        return referentiel.designations().designe(locataire, SexeValidator.ROLE_SEXE)
                .flatMap(catalogue -> referentiel.valeurs().valeurs(locataire, catalogue.toString()).stream()
                        .filter(valeur -> valeur.id().equals(sexe)).map(ValeurCatalogueVue::code).findFirst());
    }
}
