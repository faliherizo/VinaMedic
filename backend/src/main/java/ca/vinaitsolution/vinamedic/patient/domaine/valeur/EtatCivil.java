package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Données d'identité fixes nécessaires au rapprochement et aux déclarations (SI-SPIN, A-15) ; le sexe, facultatif, est une valeur du
 * catalogue désigné (ST-13 bis) ; les autres données sont des champs configurables (MCD §0.4).
 */
public record EtatCivil(NomPatient nom, DateNaissance dateNaissance, Optional<SexeRef> sexe) {

    public EtatCivil {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(dateNaissance, "dateNaissance");
        Objects.requireNonNull(sexe, "sexe");
    }

    /** État civil sans sexe connu. */
    public EtatCivil(NomPatient nom, DateNaissance dateNaissance) {
        this(nom, dateNaissance, Optional.empty());
    }
}
