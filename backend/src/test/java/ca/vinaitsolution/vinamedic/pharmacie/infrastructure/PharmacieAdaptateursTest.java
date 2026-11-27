package ca.vinaitsolution.vinamedic.pharmacie.infrastructure;

import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienRepositoryContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ParametresPharmacieContrat;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.ReferentielAntimicrobiensContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrats de la pharmacie contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class PharmacieAdaptateursTest extends IntegrationPostgres implements AntimicrobienRepositoryContrat,
        ReferentielAntimicrobiensContrat, ParametresPharmacieContrat {

    @Autowired
    private AntimicrobienRepository antimicrobiens;

    @Autowired
    private AntimicrobienLecture lecture;

    @Autowired
    private ReferentielAntimicrobiens referentiel;

    @Autowired
    private ParametresPharmacieRepository parametres;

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
