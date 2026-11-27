package ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Codes d'observation (OBX-3.1) qui portent un organisme, propres au tenant : LOINC ou codes locaux des SIL (Q-34) ; jamais
 * une liste figée dans le logiciel (ADR 0005).
 */
public record CodesObservation(List<String> codes) {

    public static final int MAXIMUM = 20;
    public static final String INVALIDES = "laboratoire.parametres.codes-invalides";
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9._-]{1,40}");

    public CodesObservation {
        codes = List.copyOf(codes);
        boolean estInvalide = codes.size() > MAXIMUM || new HashSet<>(codes).size() != codes.size()
                || codes.stream().anyMatch(code -> !CODE.matcher(code).matches());
        if (estInvalide) {
            throw ValidationEchouee.surLeChamp("codesObservationOrganisme", INVALIDES);
        }
    }

    public static CodesObservation aucun() {
        return new CodesObservation(List.of());
    }

    public boolean contient(String code) {
        return codes.contains(code);
    }
}
