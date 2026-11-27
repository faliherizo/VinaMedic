package ca.vinaitsolution.vinamedic.patient.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Identifiant tel que conservé : type, portée éventuelle, valeur chiffrée, empreinte et masque — jamais en clair. */
public record IdentifiantProtege(TypeIdentifiantRef type, Optional<InstallationRef> installation,
                                 ValeurProtegee valeur, boolean estUnique) {

    public IdentifiantProtege {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(valeur, "valeur");
    }

    public boolean memeTypeEtPortee(IdentifiantProtege autre) {
        return type.equals(autre.type) && installation.equals(autre.installation);
    }
}
