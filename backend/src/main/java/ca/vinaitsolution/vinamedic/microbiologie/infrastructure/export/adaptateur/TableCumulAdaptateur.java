package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.AntimicrobienCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.OrganismeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PourcentageSensible;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Table commune aux formats d'export de l'antibiogramme cumulé (EF-06) : en-têtes traduits dans la langue de la requête, une ligne
 * par case dans l'ordre des lignes puis des colonnes de l'écran ; une case sous le seuil porte la mention « Moins de N isolats » au
 * lieu du % S (R-8). Aucun renseignement personnel : des compteurs seulement.
 */
@Component
public class TableCumulAdaptateur {

    static final List<String> COLONNES = List.of("organisme", "antimicrobien", "classeAtc", "isolatsOrganisme", "testes",
            "sensibles", "intermediaires", "resistants", "pourcentageSensible");
    private static final String PREFIXE = "microbiologie.cumul.export.";
    private static final String LANGUE_DE_REFERENCE = "fr-CA";

    private final MessageSource messages;

    /** Cellule : texte, et sa valeur numérique quand elle en a une (cellule numérique d'un classeur). */
    public record Cellule(String texte, Optional<BigDecimal> nombre) {

        public Cellule {
            Objects.requireNonNull(texte, "texte");
            Objects.requireNonNull(nombre, "nombre");
        }

        static Cellule texte(String texte) {
            return new Cellule(texte, Optional.empty());
        }

        static Cellule nombre(BigDecimal nombre) {
            return new Cellule(nombre.toPlainString(), Optional.of(nombre));
        }

        static Cellule entier(int nombre) {
            return nombre(BigDecimal.valueOf(nombre));
        }
    }

    public TableCumulAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    public List<String> entetes() {
        return COLONNES.stream().map(colonne -> traduire(PREFIXE + colonne)).toList();
    }

    public List<List<Cellule>> lignes(AntibiogrammeCumuleVue antibiogramme) {
        Map<UUID, OrganismeCumule> organismes = antibiogramme.organismes().stream()
                .collect(Collectors.toMap(OrganismeCumule::id, Function.identity()));
        Map<String, AntimicrobienCumule> antimicrobiens = antibiogramme.antimicrobiens().stream()
                .collect(Collectors.toMap(AntimicrobienCumule::code, Function.identity()));
        List<UUID> ordreLignes = antibiogramme.organismes().stream().map(OrganismeCumule::id).toList();
        List<String> ordreColonnes = antibiogramme.antimicrobiens().stream().map(AntimicrobienCumule::code).toList();
        return antibiogramme.cases().stream()
                .sorted(Comparator.comparingInt((CaseCumulee cellule) -> ordreLignes.indexOf(cellule.organisme()))
                        .thenComparingInt(cellule -> ordreColonnes.indexOf(cellule.antimicrobien().valeur())))
                .map(cellule -> ligne(cellule, organismes.get(cellule.organisme()),
                        antimicrobiens.get(cellule.antimicrobien().valeur()), antibiogramme.seuilMinimal())).toList();
    }

    private List<Cellule> ligne(CaseCumulee cellule, OrganismeCumule organisme, AntimicrobienCumule antimicrobien, int seuil) {
        Cellule pourcentage = cellule.pourcentage().map(PourcentageSensible::valeur).map(Cellule::nombre)
                .orElseGet(() -> Cellule.texte(messages.getMessage(PREFIXE + "sous-seuil", new Object[] {seuil},
                        LocaleContextHolder.getLocale())));
        return Stream.of(Cellule.texte(libelle(organisme.libelles(), organisme.code().orElse(organisme.id().toString()))),
                Cellule.texte(antimicrobien.abreviation().orElse(antimicrobien.code())),
                Cellule.texte(antimicrobien.classeAtc().orElse("")), Cellule.entier(organisme.isolats()),
                Cellule.entier(cellule.compte().testes()), Cellule.entier(cellule.compte().sensibles()),
                Cellule.entier(cellule.compte().intermediaires()), Cellule.entier(cellule.compte().resistants()), pourcentage)
                .toList();
    }

    private static String libelle(Map<String, String> libelles, String aDefaut) {
        Locale langue = LocaleContextHolder.getLocale();
        return Optional.ofNullable(libelles.get(langue.toLanguageTag())).or(() -> Optional.ofNullable(libelles.get(LANGUE_DE_REFERENCE)))
                .orElse(aDefaut);
    }

    private String traduire(String code) {
        return messages.getMessage(code, null, code, LocaleContextHolder.getLocale());
    }
}
