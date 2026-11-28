package ca.vinaitsolution.vinamedic.pharmacie.application;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientSourceVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.ListerAdministrationsPatientRequete;
import ca.vinaitsolution.vinamedic.pharmacie.application.requete.gestionnaire.ListerAdministrationsPatientGestionnaire;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.UsagerIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeJours;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationsMemoire;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobiensMemoire;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Lecture des administrations d'un usager (VM-04, CA-8) : l'usager doit exister dans le tenant, sinon 404 indistinct. */
class ListerAdministrationsPatientGestionnaireTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID connu = UUID.randomUUID();
    private final AntimicrobiensMemoire antimicrobiens = new AntimicrobiensMemoire();
    private final AdministrationsMemoire administrations = new AdministrationsMemoire(antimicrobiens);
    private final RepertoirePatients patients = new RepertoirePatients() {
        @Override
        public List<String> rapprocher(LocataireId tenant, String codeType, String valeur) {
            return List.of();
        }

        @Override
        public String inscrire(LocataireId tenant, PatientSourceVue patient) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existe(LocataireId tenant, String patientId) {
            return tenant.equals(locataire) && Set.of(connu.toString()).contains(patientId);
        }
    };
    private final ListerAdministrationsPatientGestionnaire liste = new ListerAdministrationsPatientGestionnaire(administrations,
            patients);

    @Test
    void doitListerLesAdministrationsDUnUsagerDuTenant() {
        // Arrange
        Antimicrobien antimicrobien = AntimicrobienFabrique.antimicrobien(locataire, "PIP-TAZO");
        antimicrobiens.ajouter(antimicrobien);
        administrations.ajouter(AdministrationFabrique.ajout(AdministrationFabrique.faits(new PatientRef(connu), antimicrobien,
                AdministrationFabrique.MATIN), locataire, "EXE-1"));

        // Act
        Page<AdministrationVue> page = liste.traiter(new ListerAdministrationsPatientRequete(locataire, connu, PeriodeJours.TOUTE,
                new Pagination(1, 20)));

        // Assert
        assertThat(page.elements()).extracting(AdministrationVue::identifiantSource).containsExactly("EXE-1");
    }

    @Test
    void doitTenirPourIntrouvableUnUsagerInconnuDuTenant() {
        // Arrange
        ListerAdministrationsPatientRequete requete = new ListerAdministrationsPatientRequete(locataire, UUID.randomUUID(),
                PeriodeJours.TOUTE, new Pagination(1, 20));

        // Act & Assert
        assertThatThrownBy(() -> liste.traiter(requete)).isInstanceOf(UsagerIntrouvable.class);
    }
}
