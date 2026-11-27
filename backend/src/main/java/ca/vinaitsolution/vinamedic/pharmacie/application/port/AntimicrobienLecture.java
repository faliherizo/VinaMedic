package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;

import java.time.LocalDate;
import java.util.Optional;

/** Lecture des antimicrobiens du tenant, triés par code ; l'état est calculé à la date de référence. */
public interface AntimicrobienLecture {

    Page<AntimicrobienVue> lister(LocataireId locataire, LocalDate reference, Pagination pagination);

    Optional<AntimicrobienVue> lire(LocataireId locataire, AntimicrobienId id, LocalDate reference);
}
