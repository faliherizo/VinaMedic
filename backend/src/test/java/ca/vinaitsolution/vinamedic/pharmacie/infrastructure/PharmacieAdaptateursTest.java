package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationsContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienRepositoryContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ReferentielAntimicrobiensContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.RepriseReferentielContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrats de la pharmacie contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class PharmacieAdaptateursTest extends IntegrationPostgres implements AntimicrobienRepositoryContrat,
        ReferentielAntimicrobiensContrat, ParametresPharmacieContrat, AdministrationsContrat, RepriseReferentielContrat {

    @Autowired
    private AdministrationRepository administrations;

    @Autowired
    private AdministrationLecture lectureAdministrations;

    @Autowired
    private AdministrationsPatient administrationsPatient;

    @Override
    public AdministrationRepository administrations() {
        return administrations;
    }

    @Override
    public AdministrationLecture lectureAdministrations() {
        return lectureAdministrations;
    }

    @Override
    public AdministrationsPatient administrationsPatient() {
        return administrationsPatient;
    }

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @Autowired
    private AntimicrobienLecture lecture;

    @Autowired
    private ReferentielAntimicrobiens referentiel;

    @Autowired
    private ParametresPharmacieRepository parametres;

    @Autowired
    private RepriseLecture reprises;

    @Override
    public RepriseLecture reprises() {
        return reprises;
    }

    @Override
    public AntimicrobienRepository antimicrobiens() {
        return antimicrobiens;
    }

    @Override
    public AntimicrobienLecture lecture() {
        return lecture;
    }

    @Override
    public ReferentielAntimicrobiens referentiel() {
        return referentiel;
    }

    @Override
    public ParametresPharmacieRepository parametres() {
        return parametres;
    }
}
