package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;

/** Contrat des administrations contre la doublure en mémoire. */
class AdministrationsMemoireTest implements AdministrationsContrat {

    private final AntimicrobiensMemoire antimicrobiens = new AntimicrobiensMemoire();
    private final AdministrationsMemoire memoire = new AdministrationsMemoire(antimicrobiens);

    @Override
    public AntimicrobienRepository antimicrobiens() {
        return antimicrobiens;
    }

    @Override
    public AdministrationRepository administrations() {
        return memoire;
    }

    @Override
    public AdministrationLecture lectureAdministrations() {
        return memoire;
    }

    @Override
    public AdministrationsPatient administrationsPatient() {
        return memoire;
    }
}
