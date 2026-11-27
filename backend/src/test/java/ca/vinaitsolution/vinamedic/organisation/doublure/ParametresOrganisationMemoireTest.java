package ca.vinaitsolution.vinamedic.organisation.doublure;

import ca.vinaitsolution.vinamedic.organisation.domaine.port.ParametresOrganisationRepository;

class ParametresOrganisationMemoireTest implements ParametresOrganisationContrat {

    private final ParametresOrganisationMemoire memoire = new ParametresOrganisationMemoire();

    @Override
    public ParametresOrganisationRepository parametres() {
        return memoire;
    }
}
