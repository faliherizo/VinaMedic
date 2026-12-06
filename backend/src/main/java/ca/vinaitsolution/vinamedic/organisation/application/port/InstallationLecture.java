package ca.vinaitsolution.vinamedic.organisation.application.port;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinamedic.organisation.domaine.valeur.UniteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Projections de la structure du tenant (référentiels bornés à 200). */
public interface InstallationLecture {

    @ReferentielBorne
    List<InstallationVue> lister(LocataireId locataire, LocalDate aujourdhui);

    Optional<InstallationVue> parIdentifiant(LocataireId locataire, InstallationId id, LocalDate aujourdhui);

    @ReferentielBorne
    List<UniteVue> unites(LocataireId locataire, InstallationId installation);

    /** Installations de ces identifiants, en une lecture (sous-ensemble du référentiel) ; un identifiant inconnu est omis (VM-27). */
    @ReferentielBorne
    List<InstallationVue> parIdentifiants(LocataireId locataire, Set<InstallationId> ids, LocalDate aujourdhui);

    /** Unités de ces identifiants, toutes installations confondues, en une lecture ; un identifiant inconnu est omis (VM-27). */
    @ReferentielBorne
    List<UniteVue> unitesParIdentifiants(LocataireId locataire, Set<UniteId> ids);
}
