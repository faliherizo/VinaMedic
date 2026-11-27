package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.InstallationsPatient;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.InstallationRef;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Doublure du port {@link InstallationsPatient} : seules les installations déclarées actives le sont. */
public final class InstallationsPatientMemoire implements InstallationsPatient {

    private final Set<List<Object>> actives = new HashSet<>();

    public InstallationsPatientMemoire avec(LocataireId locataire, UUID installation) {
        actives.add(List.of(locataire, new InstallationRef(installation)));
        return this;
    }

    @Override
    public boolean estActive(LocataireId locataire, InstallationRef installation) {
        return actives.contains(List.of(locataire, installation));
    }
}
