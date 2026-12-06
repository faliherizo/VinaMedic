package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import java.util.Map;
import java.util.HashMap;
import org.springframework.jdbc.core.simple.JdbcClient;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.SejoursInstallationSql;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ParcoursListeMappeur;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.application.critere.CriteresSejours;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejourLecture;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourVue;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur.ParcoursPersistanceMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public class SejourLectureAdaptateur implements SejourLecture {

    private final SejourDepot depot;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    public SejourLectureAdaptateur(SejourDepot depot, PorteeLocataire portee, JdbcClient jdbc) {
        this.depot = depot;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<SejourVue> sejoursDe(LocataireId locataire, PatientRef patient) {
        portee.appliquer(locataire);
        return depot.findFirst200ByLocataireIdAndPatientIdOrderByAdmisLeDesc(locataire.valeur(), patient.valeur()).stream()
                .map(ParcoursPersistanceMappeur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SejourListeVue> sejours(LocataireId locataire, CriteresSejours criteres) {
        portee.appliquer(locataire);
        Map<String, Object> parametres = new HashMap<>();
        parametres.put("locataire", locataire.valeur());
        parametres.put("installation", criteres.installation());
        parametres.put("debut", criteres.periode().debut().atStartOfDay());
        parametres.put("fin", criteres.periode().fin().plusDays(1).atStartOfDay());
        parametres.put("maintenant", criteres.maintenant());
        String filtres = filtres(criteres.filtres(), parametres);
        long total = jdbc.sql(SejoursInstallationSql.DENOMBREMENT + filtres).params(parametres).query(Long.class).single();
        parametres.put("limite", criteres.pagination().taille());
        parametres.put("decalage", criteres.pagination().decalage());
        List<SejourListeVue> elements = jdbc.sql(SejoursInstallationSql.SELECTION + filtres
                        + SejoursInstallationSql.tri(criteres.tri().champ(), criteres.tri().estDescendant()) + SejoursInstallationSql.PAGE)
                .params(parametres).query((ligne, rang) -> ParcoursListeMappeur.sejour(ligne)).list();
        return new Page<>(elements, criteres.pagination().page(), criteres.pagination().taille(), total);
    }

    private static String filtres(CriteresSejours.Filtres filtres, Map<String, Object> parametres) {
        StringBuilder clauses = new StringBuilder();
        filtres.specialite().ifPresent(code -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_SPECIALITE, Map.entry("specialite", code)));
        filtres.medecin().ifPresent(code -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_MEDECIN, Map.entry("medecin", code)));
        filtres.dureeMinimale().ifPresent(jours -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_DUREE_MINIMALE,
                Map.entry("dureeMinimale", jours)));
        filtres.dureeMaximale().ifPresent(jours -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_DUREE_MAXIMALE,
                Map.entry("dureeMaximale", jours)));
        filtres.raison().ifPresent(code -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_RAISON, Map.entry("raison", code)));
        CriteresSejours.Profil profil = filtres.profil();
        profil.sexe().ifPresent(code -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_SEXE, Map.entry("sexe", code)));
        profil.ageMinimal().ifPresent(age -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_AGE_MINIMAL, Map.entry("ageMinimal", age)));
        profil.ageMaximal().ifPresent(age -> ajouter(clauses, parametres, SejoursInstallationSql.FILTRE_AGE_MAXIMAL, Map.entry("ageMaximal", age)));
        return clauses.toString();
    }

    private static void ajouter(StringBuilder clauses, Map<String, Object> parametres, String fragment, Map.Entry<String, Object> parametre) {
        clauses.append(fragment);
        parametres.put(parametre.getKey(), parametre.getValue());
    }
}
