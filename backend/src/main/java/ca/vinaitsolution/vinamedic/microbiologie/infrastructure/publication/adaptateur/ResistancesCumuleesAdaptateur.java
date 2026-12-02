package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Profils de résistance et isolats publiés (VM-15, VM-16) : délègue au calcul de l'antibiogramme cumulé (VM-14) et en rend les cases en types neutres. */
@Component
public class ResistancesCumuleesAdaptateur implements ResistancesCumulees {

    static final String ORGANISME_INVALIDE = "microbiologie.cumul.organisme-invalide";
    static final String LIEU_INVALIDE = "microbiologie.cumul.lieu-invalide";

    private final CalculerAntibiogrammeCumuleGestionnaire calcul;

    public ResistancesCumuleesAdaptateur(CalculerAntibiogrammeCumuleGestionnaire calcul) {
        this.calcul = calcul;
    }

    @Override
    public List<ResistancePublieeVue> calculer(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres) {
        AntibiogrammeCumuleVue cumul = cumuler(locataire, new Periode(du, au), filtres);
        Map<UUID, AntibiogrammeCumuleVue.OrganismeCumule> organismes = cumul.organismes().stream()
                .collect(Collectors.toMap(AntibiogrammeCumuleVue.OrganismeCumule::id, Function.identity()));
        Map<String, AntibiogrammeCumuleVue.AntimicrobienCumule> antimicrobiens = cumul.antimicrobiens().stream()
                .collect(Collectors.toMap(AntibiogrammeCumuleVue.AntimicrobienCumule::code, Function.identity(), (un, autre) -> un));
        return cumul.cases().stream().map(cas -> new ResistancePublieeVue(Optional.ofNullable(organismes.get(cas.organisme()))
                        .map(AntibiogrammeCumuleVue.OrganismeCumule::libelles).orElse(Map.of()), cas.antimicrobien().valeur(),
                Optional.ofNullable(antimicrobiens.get(cas.antimicrobien().valeur())).map(AntibiogrammeCumuleVue.AntimicrobienCumule::libelles)
                        .orElse(Map.of()), new ResistancePublieeVue.Comptes(cas.compte().sensibles(), cas.compte().intermediaires(),
                cas.compte().resistants()), cas.pourcentage().map(pourcentage -> pourcentage.valeur()))).toList();
    }

    @Override
    public List<IsolatsOrganismeVue> isolats(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres) {
        Filtres sansAntimicrobien = new Filtres(filtres.organismes(), Set.of(), filtres.perimetre());
        return cumuler(locataire, new Periode(du, au), sansAntimicrobien).organismes().stream()
                .map(organisme -> new IsolatsOrganismeVue(organisme.id().toString(), organisme.libelles(), organisme.isolats())).toList();
    }

    private record Periode(LocalDate du, LocalDate au) {
    }

    private AntibiogrammeCumuleVue cumuler(LocataireId locataire, Periode periode, Filtres filtres) {
        return calcul.traiter(new CalculerAntibiogrammeCumuleRequete(locataire, new CriteresCumul(Optional.of(periode.du()),
                Optional.of(periode.au()), identifiants(filtres.perimetre().installations(), "installations", LIEU_INVALIDE),
                identifiants(filtres.perimetre().unites(), "unites", LIEU_INVALIDE), List.of(),
                identifiants(filtres.organismes(), "organismes", ORGANISME_INVALIDE), List.copyOf(filtres.antimicrobiens()), List.of())));
    }

    /** Identifiants en UUID textuels ; une valeur illisible est refusée sur son champ (400). */
    private static List<UUID> identifiants(Set<String> textes, String champ, String code) {
        try {
            return textes.stream().map(UUID::fromString).toList();
        } catch (IllegalArgumentException illisible) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
    }
}
