package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Isolat reconnu dans un groupe OBR : son numéro, le code source de son organisme et ses OBX de sensibilité. */
public record IsolatClasse(NumeroIsolat numero, String codeOrganisme, List<ObservationSource> sensibilites) {

    public IsolatClasse {
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(codeOrganisme, "codeOrganisme");
        sensibilites = List.copyOf(sensibilites);
    }
}
