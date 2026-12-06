package ca.vinaitsolution.vinamedic.intervention.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.ChampFiltre;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Filtres combinés de la liste des interventions (EF-04, VM-26) : types, résultats et unités à valeurs multiples (OU entre les valeurs,
 * ET entre filtres ; vide : aucune restriction) et période sur la date de l'intervention, bornes incluses, chacune facultative. Au plus
 * {@value ChampFiltre#VALEURS_MAXIMUM} valeurs par filtre ; toutes les erreurs sont rapportées en une fois, champ par champ.
 */
public record FiltresInterventions(Set<String> types, Set<String> resultats, Set<UUID> unites, Optional<LocalDate> du,
                                   Optional<LocalDate> au) {

    static final String TROP_DE_VALEURS = "intervention.filtre.trop-de-valeurs";
    static final String DATE_INVALIDE = "intervention.filtre.date-invalide";
    static final String PERIODE_INVERSEE = "intervention.filtre.periode-inversee";
    private static final Pattern CODE = Pattern.compile("[A-Z0-9][A-Z0-9_.-]{0,39}");
    static final ChampFiltre TYPE = new ChampFiltre("type", CODE, "intervention.filtre.type-invalide", TROP_DE_VALEURS);
    static final ChampFiltre RESULTAT = new ChampFiltre("resultat", CODE, "intervention.filtre.resultat-invalide", TROP_DE_VALEURS);
    static final ChampFiltre UNITE = new ChampFiltre("unite",
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"),
            "intervention.filtre.unite-invalide", TROP_DE_VALEURS);
    // Déclaré après les champs : son constructeur s'en sert à l'initialisation de la classe.
    public static final FiltresInterventions AUCUN = new FiltresInterventions(Set.of(), Set.of(), Set.of(), Optional.empty(),
            Optional.empty());

    public FiltresInterventions {
        types = Set.copyOf(types);
        resultats = Set.copyOf(resultats);
        unites = Set.copyOf(unites);
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        List<ErreurChamp> erreurs = new ArrayList<>();
        TYPE.verifier(types, erreurs);
        RESULTAT.verifier(resultats, erreurs);
        UNITE.borner(unites, erreurs);
        if (du.isPresent() && au.filter(fin -> fin.isBefore(du.get())).isPresent()) {
            erreurs.add(new ErreurChamp("au", PERIODE_INVERSEE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    /**
     * Filtres saisis (paramètres de la requête) : unités par leur identifiant, dates au format AAAA-MM-JJ ; les valeurs vides sont
     * ignorées.
     *
     * @throws ValidationEchouee nommant chaque champ refusé
     */
    public static FiltresInterventions saisis(Set<String> types, Set<String> resultats, Set<String> unites, Periode periode) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        Set<UUID> unitesLues = UNITE.lire(unites, texte -> Optional.of(UUID.fromString(texte)), erreurs);
        Optional<LocalDate> du = date(periode.du(), "du", erreurs);
        Optional<LocalDate> au = date(periode.au(), "au", erreurs);
        try {
            FiltresInterventions filtres = new FiltresInterventions(ChampFiltre.nonVides(types), ChampFiltre.nonVides(resultats),
                    unitesLues, du, au);
            if (erreurs.isEmpty()) {
                return filtres;
            }
        } catch (ValidationEchouee refus) {
            erreurs.addAll(refus.erreurs());
        }
        throw new ValidationEchouee(erreurs);
    }

    /** L'intervention (type, résultat éventuel, date) répond-elle aux filtres hors unité ? */
    public boolean retient(String type, Optional<String> resultat, LocalDate le) {
        return (types.isEmpty() || types.contains(type))
                && (resultats.isEmpty() || resultat.filter(resultats::contains).isPresent())
                && du.filter(le::isBefore).isEmpty() && au.filter(le::isAfter).isEmpty();
    }

    private static Optional<LocalDate> date(Optional<String> saisie, String champ, List<ErreurChamp> erreurs) {
        Optional<String> texte = saisie.map(String::strip).filter(valeur -> !valeur.isEmpty());
        try {
            return texte.map(LocalDate::parse);
        } catch (DateTimeParseException illisible) {
            erreurs.add(new ErreurChamp(champ, DATE_INVALIDE));
            return Optional.empty();
        }
    }

    /** Période saisie : bornes au format AAAA-MM-JJ, chacune facultative. */
    public record Periode(Optional<String> du, Optional<String> au) {

        public Periode {
            Objects.requireNonNull(du, "du");
            Objects.requireNonNull(au, "au");
        }
    }
}
