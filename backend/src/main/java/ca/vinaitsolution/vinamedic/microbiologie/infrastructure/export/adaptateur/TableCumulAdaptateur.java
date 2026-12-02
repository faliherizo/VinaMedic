package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinamedic.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.AntimicrobienCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue.OrganismeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PourcentageSensible;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

    public TableCumulAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    /** Tableau exporté (VM-14b) : contexte (période, périmètre, seuil, version des paramètres), en-têtes et lignes traduits. */
    public TableExport table(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre) {
        return new TableExport(traduire(PREFIXE + "titre"), new TableExport.Contexte(traduire(PREFIXE + "contexte"),
                contexte(antibiogramme, perimetre)), entetes(), lignes(antibiogramme));
    }

    private List<List<String>> contexte(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre) {
        return List.of(paire("periode", antibiogramme.periode().du() + " → " + antibiogramme.periode().au()),
                paire("seuil", Integer.toString(antibiogramme.seuilMinimal())),
                paire("version", Long.toString(antibiogramme.versionParametres())),
                paire("installations", noms(perimetre.installations())), paire("unites", noms(perimetre.unites())),
                paire("typesSpecimen", noms(perimetre.typesSpecimen())), paire("organismes", noms(perimetre.organismes())),
                paire("antimicrobiens", valeurs(perimetre.antimicrobiens())), paire("classesAtc", valeurs(perimetre.classesAtc())));
    }

    private List<String> paire(String cle, String valeur) {
        return List.of(traduire(PREFIXE + "contexte." + cle), valeur);
    }

    private String noms(List<PerimetreCumulVue.ValeurNommee> valeurs) {
        return valeurs(valeurs.stream().map(valeur -> libelle(valeur.libelles(), valeur.code())).toList());
    }

    /** Valeurs d'un filtre jointes ; sans filtre, « Tous ». */
    private String valeurs(List<String> valeurs) {
        return valeurs.isEmpty() ? traduire(PREFIXE + "contexte.tous") : String.join(", ", valeurs);
    }

    public List<String> entetes() {
        return COLONNES.stream().map(colonne -> traduire(PREFIXE + colonne)).toList();
    }

    public List<List<CelluleExport>> lignes(AntibiogrammeCumuleVue antibiogramme) {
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

    private List<CelluleExport> ligne(CaseCumulee cellule, OrganismeCumule organisme, AntimicrobienCumule antimicrobien, int seuil) {
        CelluleExport pourcentage = cellule.pourcentage().map(PourcentageSensible::valeur).map(CelluleExport::nombre)
                .orElseGet(() -> CelluleExport.de(messages.getMessage(PREFIXE + "sous-seuil", new Object[] {seuil},
                        LocaleContextHolder.getLocale())));
        return Stream.of(CelluleExport.de(libelle(organisme.libelles(), organisme.code().orElse(organisme.id().toString()))),
                CelluleExport.de(antimicrobien.abreviation().orElse(antimicrobien.code())),
                CelluleExport.de(antimicrobien.classeAtc().orElse("")), CelluleExport.entier(organisme.isolats()),
                CelluleExport.entier(cellule.compte().testes()), CelluleExport.entier(cellule.compte().sensibles()),
                CelluleExport.entier(cellule.compte().intermediaires()), CelluleExport.entier(cellule.compte().resistants()), pourcentage)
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
