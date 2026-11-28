package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.PresencesUnitesSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Présences lues dans la portée du tenant (RLS) en une requête, limite + 1 lignes pour savoir si la limite est dépassée. */
@Component
public class PresencesUnitesAdaptateur implements PresencesUnites {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PresencesUnitesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public LotPresencesVue presences(LocataireId locataire, LocalDate du, LocalDate au, int limite) {
        portee.appliquer(locataire);
        List<PresenceUniteVue> lues = jdbc.sql(PresencesUnitesSql.PRESENCES).param("locataire", locataire.valeur())
                .param("debut", du.atStartOfDay()).param("fin", au.plusDays(1).atStartOfDay()).param("limite", limite + 1)
                .query((ligne, rang) -> presence(ligne)).list();
        boolean depasse = lues.size() > limite;
        return new LotPresencesVue(depasse ? lues.subList(0, limite) : lues, depasse);
    }

    private static PresenceUniteVue presence(ResultSet ligne) throws SQLException {
        return new PresenceUniteVue(ligne.getObject("sejour_id", UUID.class), ligne.getObject("patient_id", UUID.class),
                ligne.getObject("installation_id", UUID.class), ligne.getObject("unite_id", UUID.class),
                ligne.getObject("debut", LocalDateTime.class), Optional.ofNullable(ligne.getObject("fin", LocalDateTime.class)));
    }
}
