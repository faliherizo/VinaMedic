package ca.vinaitsolution.vinamedic.microbiologie.infrastructure;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeCumuleContrat;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la lecture de l'antibiogramme cumulé contre la requête SQL, PostgreSQL réel, rôle soumis à la RLS. */
class AntibiogrammeCumuleAdaptateurTest extends IntegrationPostgres implements AntibiogrammeCumuleContrat {

    @Autowired
    private AntibiogrammeRepository antibiogrammes;

    @Autowired
    private AntibiogrammeCumuleLecture lecture;

    @Override
    public AntibiogrammeRepository antibiogrammes() {
        return antibiogrammes;
    }

    @Override
    public AntibiogrammeCumuleLecture lecture() {
        return lecture;
    }
}
