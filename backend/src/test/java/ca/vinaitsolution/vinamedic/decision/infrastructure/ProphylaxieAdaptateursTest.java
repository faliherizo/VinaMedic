package ca.vinaitsolution.vinamedic.decision.infrastructure;

import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.doublure.ProphylaxieContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;

/** Contrat des cas chirurgicaux contre Spring Data JPA, les lectures SQL et PostgreSQL réel, rôle applicatif soumis à la RLS. */
class ProphylaxieAdaptateursTest extends IntegrationPostgres implements ProphylaxieContrat {

    @Autowired
    private ChirurgieRepository chirurgies;

    @Autowired
    private ChirurgieLecture lecture;

    @Autowired
    private ActesChirurgicaux actes;

    @Override
    public ChirurgieRepository chirurgies() {
        return chirurgies;
    }

    @Override
    public ChirurgieLecture lecture() {
        return lecture;
    }

    @Override
    public ActesChirurgicaux actes() {
        return actes;
    }

    @Override
    public LocalDate aujourdhui() {
        return DonneesCliniquesEssai.AUJOURDHUI;
    }
}
