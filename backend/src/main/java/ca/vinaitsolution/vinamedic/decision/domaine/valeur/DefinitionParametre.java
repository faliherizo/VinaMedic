package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Paramètre déclaré par une stratégie (nom, forme, obligatoire, bornes incluses) : l'écran en construit le formulaire, le serveur
 * en vérifie chaque valeur et rapporte l'erreur au champ {@code parametres.<nom>} (EF-23 : 400 nommant le paramètre).
 */
public record DefinitionParametre(String nom, TypeParametre type, boolean estObligatoire, Optional<BigDecimal> minimum,
                                  Optional<BigDecimal> maximum) {

    public static final String OBLIGATOIRE = "decision.parametre.obligatoire";
    public static final String FORMAT_INVALIDE = "decision.parametre.format-invalide";
    public static final String HORS_BORNES = "decision.parametre.hors-bornes";
    static final int CODES_MAXIMUM = 50;
    private static final Pattern ENTIER = Pattern.compile("^\\d{1,9}$");
    private static final Pattern DECIMAL = Pattern.compile("^\\d{1,7}(\\.\\d{1,4})?$");
    private static final Pattern CODE = Pattern.compile("^[A-Za-z0-9._-]{1,40}$");

    public DefinitionParametre {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(maximum, "maximum");
    }

    public static DefinitionParametre entier(String nom, boolean estObligatoire, int minimum, int maximum) {
        return new DefinitionParametre(nom, TypeParametre.ENTIER, estObligatoire, Optional.of(BigDecimal.valueOf(minimum)),
                Optional.of(BigDecimal.valueOf(maximum)));
    }

    public static DefinitionParametre decimal(String nom, boolean estObligatoire) {
        return new DefinitionParametre(nom, TypeParametre.DECIMAL, estObligatoire, Optional.empty(), Optional.empty());
    }

    public static DefinitionParametre code(String nom, boolean estObligatoire) {
        return new DefinitionParametre(nom, TypeParametre.CODE, estObligatoire, Optional.empty(), Optional.empty());
    }

    public static DefinitionParametre codes(String nom, boolean estObligatoire) {
        return new DefinitionParametre(nom, TypeParametre.CODES, estObligatoire, Optional.empty(), Optional.empty());
    }

    public static DefinitionParametre molecules(String nom, boolean estObligatoire) {
        return new DefinitionParametre(nom, TypeParametre.MOLECULES, estObligatoire, Optional.empty(), Optional.empty());
    }

    /** Chemin du champ de la demande auquel une erreur de ce paramètre est rapportée. */
    public String champ() {
        return "parametres." + nom;
    }

    /** Erreur de la valeur reçue (absente, mal formée, hors bornes), ou rien si elle convient. */
    public Optional<ErreurChamp> verifier(Optional<String> valeur) {
        if (valeur.isEmpty()) {
            return estObligatoire ? erreur(OBLIGATOIRE) : Optional.empty();
        }
        String texte = valeur.get();
        return switch (type) {
            case ENTIER -> nombre(texte, ENTIER);
            case DECIMAL -> nombre(texte, DECIMAL);
            case CODE -> CODE.matcher(texte).matches() ? Optional.empty() : erreur(FORMAT_INVALIDE);
            case CODES, MOLECULES -> sontDesCodes(texte) ? Optional.empty() : erreur(FORMAT_INVALIDE);
        };
    }

    private Optional<ErreurChamp> nombre(String texte, Pattern forme) {
        if (!forme.matcher(texte).matches()) {
            return erreur(FORMAT_INVALIDE);
        }
        BigDecimal valeur = new BigDecimal(texte);
        boolean dansLesBornes = minimum.map(borne -> valeur.compareTo(borne) >= 0).orElse(true)
                && maximum.map(borne -> valeur.compareTo(borne) <= 0).orElse(true);
        return dansLesBornes ? Optional.empty() : erreur(HORS_BORNES);
    }

    private static boolean sontDesCodes(String texte) {
        String[] codes = texte.split(",", -1);
        return codes.length <= CODES_MAXIMUM && Arrays.stream(codes).map(String::strip).allMatch(code -> CODE.matcher(code).matches());
    }

    private Optional<ErreurChamp> erreur(String code) {
        return Optional.of(new ErreurChamp(champ(), code));
    }
}
