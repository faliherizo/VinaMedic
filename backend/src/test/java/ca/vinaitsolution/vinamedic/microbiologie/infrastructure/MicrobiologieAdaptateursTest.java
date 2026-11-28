package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammesContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des ports de la microbiologie contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle soumis à la RLS. */
class MicrobiologieAdaptateursTest extends IntegrationPostgres implements AntibiogrammesContrat {

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @Autowired
    private AntibiogrammeLecture lecture;

    @Autowired
    private HistoriqueAntibiogrammes historique;

    @Override
    public AntibiogrammeRepository antibiogrammes() {
        return antibiogrammes;
    }

    @Override
    public AntibiogrammeLecture lecture() {
        return lecture;
    }

    @Override
    public HistoriqueAntibiogrammes historique() {
        return historique;
    }
}
