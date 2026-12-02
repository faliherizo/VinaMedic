package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.IsolatsOrganismeVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ResistancePublieeVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Port publié au module {@code rapport} (VM-15, EF-07 : profils de résistance, pathogènes ciblés) : le calcul de l'antibiogramme
 * cumulé de VM-14 (premiers isolats, seuil), en types neutres, une ligne par organisme × antimicrobien testé ; filtré par
 * organismes (UUID textuels) et codes d'antimicrobien (vide : tous).
 */
public interface ResistancesCumulees {

    @LectureComposeeBornee(borne = "celles de l'antibiogramme cumulé (VM-14, ADR 0046)")
    List<ResistancePublieeVue> calculer(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres);

    /**
     * Premiers isolats de la période par organisme (VM-16, ADR 0056 : événements comme <i>C. difficile</i>, valeurs du catalogue du
     * tenant), sur le périmètre et les organismes filtrés ; les antimicrobiens filtrés sont ignorés.
     */
    @LectureComposeeBornee(borne = "celles de l'antibiogramme cumulé (VM-14, ADR 0046)")
    List<IsolatsOrganismeVue> isolats(LocataireId locataire, LocalDate du, LocalDate au, Filtres filtres);

    /** Organismes (UUID textuels) et codes d'antimicrobien retenus, sur un périmètre d'installations et d'unités (UUID textuels). */
    record Filtres(Set<String> organismes, Set<String> antimicrobiens, Perimetre perimetre) {

        public Filtres {
            organismes = Set.copyOf(organismes);
            antimicrobiens = Set.copyOf(antimicrobiens);
            java.util.Objects.requireNonNull(perimetre, "perimetre");
        }

        /** Organismes et antimicrobiens, sur tout le tenant. */
        public Filtres(Set<String> organismes, Set<String> antimicrobiens) {
            this(organismes, antimicrobiens, Perimetre.TOUT);
        }
    }

    /** Installations et unités retenues (vides : tout le tenant). */
    record Perimetre(Set<String> installations, Set<String> unites) {

        public static final Perimetre TOUT = new Perimetre(Set.of(), Set.of());

        public Perimetre {
            installations = Set.copyOf(installations);
            unites = Set.copyOf(unites);
        }
    }
}
