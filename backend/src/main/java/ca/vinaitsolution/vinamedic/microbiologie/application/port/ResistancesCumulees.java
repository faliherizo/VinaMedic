package ca.vinaitsolution.vinamedic.microbiologie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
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

    /** Organismes (UUID textuels) et codes d'antimicrobien retenus. */
    record Filtres(Set<String> organismes, Set<String> antimicrobiens) {

        public Filtres {
            organismes = Set.copyOf(organismes);
            antimicrobiens = Set.copyOf(antimicrobiens);
        }
    }
}
