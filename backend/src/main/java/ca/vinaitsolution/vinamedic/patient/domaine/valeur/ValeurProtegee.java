package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;

/** Les trois formes conservées d'une valeur d'identifiant : chiffrée, empreinte, masque. */
public record ValeurProtegee(ValeurChiffree chiffree, Empreinte empreinte, ValeurMasquee masque) {

    public ValeurProtegee {
        Objects.requireNonNull(chiffree, "chiffree");
        Objects.requireNonNull(empreinte, "empreinte");
        Objects.requireNonNull(masque, "masque");
    }
}
