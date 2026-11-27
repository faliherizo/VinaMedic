package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.patient.domaine.port.PatientRepository;

class PatientRepositoryMemoireTest implements PatientRepositoryContrat {

    private final PatientRepositoryMemoire repository = new PatientRepositoryMemoire();

    @Override
    public PatientRepository repository() {
        return repository;
    }
}
