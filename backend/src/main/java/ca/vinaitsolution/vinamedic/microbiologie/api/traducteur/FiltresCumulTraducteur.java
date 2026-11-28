package ca.vinaitsolution.vinamedic.microbiologie.api.traducteur;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.FiltresCumulDemande;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Paramètres de requête textuels → filtres typés : une date ou un UUID illisible est rapporté sous le nom de son paramètre
 * ({@code commun.validation.format-invalide}), toutes les erreurs en une fois.
 */
public final class FiltresCumulTraducteur {

    static final String FORMAT_INVALIDE = "commun.validation.format-invalide";
    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private FiltresCumulTraducteur() {
    }

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee au moins un paramètre illisible */
    public static CriteresCumul filtres(FiltresCumulDemande demande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<LocalDate> du = date(erreurs, "du", demande.du());
        Optional<LocalDate> au = date(erreurs, "au", demande.au());
        List<UUID> installations = uuids(erreurs, "installation", demande.installation());
        List<UUID> unites = uuids(erreurs, "unite", demande.unite());
        List<UUID> typesSpecimen = uuids(erreurs, "typeSpecimen", demande.typeSpecimen());
        List<UUID> organismes = uuids(erreurs, "organisme", demande.organisme());
        erreurs.verifier();
        return new CriteresCumul(du, au, installations, unites, typesSpecimen, organismes, textes(demande.antimicrobien()),
                textes(demande.classeAtc()));
    }

    private static Optional<LocalDate> date(ErreursValidation erreurs, String champ, String texte) {
        if (texte == null || texte.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalDate.parse(texte.strip()));
        } catch (DateTimeParseException illisible) {
            erreurs.ajouter(champ, FORMAT_INVALIDE);
            return Optional.empty();
        }
    }

    private static List<UUID> uuids(ErreursValidation erreurs, String champ, List<String> textes) {
        List<UUID> lus = new ArrayList<>();
        for (String texte : textes(textes)) {
            if (!UUID_TEXTE.matcher(texte).matches()) {
                erreurs.ajouter(champ, FORMAT_INVALIDE);
                return List.of();
            }
            lus.add(UUID.fromString(texte));
        }
        return lus;
    }

    private static List<String> textes(List<String> textes) {
        return textes == null ? List.of() : textes.stream().filter(texte -> texte != null && !texte.isBlank()).map(String::strip)
                .toList();
    }
}
