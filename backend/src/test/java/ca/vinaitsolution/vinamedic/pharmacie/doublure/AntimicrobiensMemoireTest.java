package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.pharmacie.application.port.AntimicrobienLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;

/** Contrats de la pharmacie contre les doublures en mémoire. */
class AntimicrobiensMemoireTest implements AntimicrobienRepositoryContrat, ReferentielAntimicrobiensContrat,
        ParametresPharmacieContrat, RepriseReferentielContrat {

    private final AntimicrobiensMemoire memoire = new AntimicrobiensMemoire();
    private final ParametresPharmacieMemoire parametres = new ParametresPharmacieMemoire();

    @Override
    public AntimicrobienRepository antimicrobiens() {
        return memoire;
    }

    @Override
    public AntimicrobienLecture lecture() {
        return memoire;
    }

    @Override
    public RepriseLecture reprises() {
        return memoire;
    }

    @Override
    public ReferentielAntimicrobiens referentiel() {
        return memoire;
    }

    @Override
    public ParametresPharmacieRepository parametres() {
        return parametres;
    }
}
