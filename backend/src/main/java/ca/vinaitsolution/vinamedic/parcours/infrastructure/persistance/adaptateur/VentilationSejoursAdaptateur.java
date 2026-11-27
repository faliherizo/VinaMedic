package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.VentilationSejours;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.TraductionCliniqueGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AxeSejourVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PeriodePresenceVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceAxeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.ValeurAxeVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.VentilationSejoursSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

/** Ventilation des séjours en base (ST-16 b) : agrégats SQL filtrés par tenant ; la RLS reste le second rideau. */
@Repository
public class VentilationSejoursAdaptateur implements VentilationSejours {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TraductionCliniqueGestionnaire traduction;

    public VentilationSejoursAdaptateur(JdbcClient jdbc, PorteeLocataire portee, TraductionCliniqueGestionnaire traduction) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.traduction = traduction;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, ValeurAxeVue> valeurs(LocataireId locataire, AxeSejourVue axe, Set<UUID> sejours) {
        if (sejours.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        UnaryOperator<ValeurAxeVue> traducteur = traducteur(locataire, axe);
        return jdbc.sql(VentilationSejoursSql.valeurs(axe)).param("locataire", locataire.valeur()).param("sejours", sejours)
                .query((ligne, rang) -> Map.entry(ligne.getObject("id", UUID.class), valeur(ligne))).list().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> traducteur.apply(entree.getValue())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PresenceAxeVue> patientsJours(LocataireId locataire, AxeSejourVue axe, PeriodePresenceVue periode) {
        portee.appliquer(locataire);
        UnaryOperator<ValeurAxeVue> traducteur = traducteur(locataire, axe);
        return jdbc.sql(VentilationSejoursSql.patientsJours(axe)).param("locataire", locataire.valeur())
                .param("installation", periode.installationId()).param("debut", periode.debut())
                .param("apres", periode.fin().plusDays(1))
                .query((ligne, rang) -> new PresenceAxeVue(traducteur.apply(valeur(ligne)), ligne.getLong("jours"))).list();
    }

    private UnaryOperator<ValeurAxeVue> traducteur(LocataireId locataire, AxeSejourVue axe) {
        if (!AxeSejourVue.SPECIALITE.equals(axe)) {
            return UnaryOperator.identity();
        }
        UnaryOperator<CliniqueVue.CodeVue> specialites = traduction.specialites(locataire);
        return valeur -> {
            String systeme = valeur.cle().substring(0, valeur.cle().indexOf('|'));
            CliniqueVue.CodeVue traduite = specialites.apply(new CliniqueVue.CodeVue(systeme, valeur.code(), Map.of()));
            return new ValeurAxeVue(valeur.cle(), valeur.code(), valeur.nom(), traduite.libelles());
        };
    }

    private static ValeurAxeVue valeur(ResultSet ligne) throws SQLException {
        String systeme = ligne.getString("systeme");
        String code = ligne.getString("code");
        return new ValeurAxeVue(systeme + "|" + code, code, Optional.ofNullable(ligne.getString("nom")), Map.of());
    }
}
