package ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/** Installation du connecteur qui a reçu l'antibiogramme (module organisation), périmètre des antibiogrammes cumulés (VM-14). */
public record InstallationRef(UUID valeur) {

    public static final String INVALIDE = "microbiologie.antibiogramme.installation-invalide";
    private static final Pattern FORMAT = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public InstallationRef {
        Objects.requireNonNull(valeur, "valeur");
    }

    /** Installation transmise en UUID textuel ; un texte mal formé est refusé par un code stable. */
    public static InstallationRef lire(String texte) {
        if (texte == null || !FORMAT.matcher(texte).matches()) {
            throw ValidationEchouee.surLeChamp("installationId", INVALIDE);
        }
        return new InstallationRef(UUID.fromString(texte));
    }
}
