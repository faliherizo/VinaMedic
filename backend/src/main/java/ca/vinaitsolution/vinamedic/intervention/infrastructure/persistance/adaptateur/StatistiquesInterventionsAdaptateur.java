package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.port.StatistiquesInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.vue.CompteInterventionsVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Comptes d'interventions par type et résultat (VM-15), en une requête agrégée bornée au tenant, habillés des catalogues. */
@Repository
public class StatistiquesInterventionsAdaptateur implements StatistiquesInterventions {

    static final String COMPTES = "SELECT type_code, resultat_code, count(*) AS nombre FROM intervention.intervention "
            + "WHERE locataire_id = :locataire AND du BETWEEN :du AND :au "
            + "AND (cardinality(CAST(:types AS varchar[])) = 0 OR type_code = ANY(CAST(:types AS varchar[]))) "
            + "GROUP BY type_code, resultat_code ORDER BY type_code, resultat_code NULLS LAST";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final CataloguesIntervention catalogues;

    public StatistiquesInterventionsAdaptateur(JdbcClient jdbc, PorteeLocataire portee, CataloguesIntervention catalogues) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.catalogues = catalogues;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CompteInterventionsVue> compter(LocataireId locataire, LocalDate du, LocalDate au, Set<String> types) {
        portee.appliquer(locataire);
        Map<String, ValeurInterventionVue> typesConnus = parCode(catalogues.types(locataire));
        Map<String, ValeurInterventionVue> resultatsConnus = parCode(catalogues.resultats(locataire));
        return jdbc.sql(COMPTES).param("locataire", locataire.valeur()).param("du", du).param("au", au)
                .param("types", types.toArray(String[]::new))
                .query((ligne, rang) -> new CompteInterventionsVue(valeur(typesConnus, ligne.getString("type_code")),
                        Optional.ofNullable(ligne.getString("resultat_code")).map(code -> valeur(resultatsConnus, code)),
                        ligne.getLong("nombre"))).list();
    }

    private static Map<String, ValeurInterventionVue> parCode(List<ValeurInterventionVue> valeurs) {
        return valeurs.stream().collect(Collectors.toMap(ValeurInterventionVue::code, Function.identity(), (une, autre) -> une));
    }

    private static ValeurInterventionVue valeur(Map<String, ValeurInterventionVue> connues, String code) {
        return Optional.ofNullable(connues.get(code)).orElseGet(() -> ValeurInterventionVue.inconnue(code));
    }
}
