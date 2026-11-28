package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Antimicrobien du référentiel tel que le calcul le lit : code, code ATC (niveau 5), classe (niveau 4) et DDD datées. */
public record Molecule(String code, Optional<String> codeAtc, Optional<String> classeAtc, List<DddDatee> ddd) {

    public Molecule {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(codeAtc, "codeAtc");
        Objects.requireNonNull(classeAtc, "classeAtc");
        ddd = List.copyOf(ddd);
    }

    /** DDD de la voie en vigueur ce jour-là : la plus récente dont la date d'effet ne dépasse pas le jour. */
    public Optional<DddDatee> dddEnVigueur(String voie, LocalDate jour) {
        return ddd.stream().filter(reference -> reference.voie().equals(voie) && !reference.effetDu().isAfter(jour))
                .max(Comparator.comparing(DddDatee::effetDu));
    }

    /** Le code ATC de la molécule commence-t-il par ce préfixe (J01, J01D, J01DD…) ? */
    public boolean appartientA(String prefixeAtc) {
        return codeAtc.map(code -> code.startsWith(prefixeAtc)).orElse(false);
    }
}
