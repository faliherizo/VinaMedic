package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ResistancesCumulees;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire.CalculerAntibiogrammeCumuleGestionnaire;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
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

/** Profils de résistance publiés (VM-15) : délègue au calcul de l'antibiogramme cumulé (VM-14) et en rend les cases en types neutres. */
@Component
public class ResistancesCumuleesAdaptateur implements ResistancesCumulees {

    static final String ORGANISME_INVALIDE = "microbiologie.cumul.organisme-invalide";

    private final CalculerAntibiogrammeCumuleGestionnaire calcul;

    public ResistancesCumuleesAdaptateur(CalculerAntibiogrammeCumuleGestionnaire calcul) {
        this.calcul = calcul;
    }

    @Override
    public List<ResistancePublieeVue> calculer(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres) {
        AntibiogrammeCumuleVue cumul = calcul.traiter(new CalculerAntibiogrammeCumuleRequete(locataire, new CriteresCumul(Optional.of(du),
                Optional.of(au), List.of(), List.of(), List.of(), organismes(filtres.organismes()),
                List.copyOf(filtres.antimicrobiens()), List.of())));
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

    /** Organismes en UUID textuels ; une valeur illisible est refusée sur le champ {@code organismes} (400). */
    private static List<UUID> organismes(Set<String> textes) {
        try {
            return textes.stream().map(UUID::fromString).toList();
        } catch (IllegalArgumentException illisible) {
            throw ValidationEchouee.surLeChamp("organismes", ORGANISME_INVALIDE);
        }
    }
}
