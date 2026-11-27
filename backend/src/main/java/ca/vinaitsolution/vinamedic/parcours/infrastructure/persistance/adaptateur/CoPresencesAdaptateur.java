package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.CoPresences;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CoPresenceVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.CoPresencesSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** Co-présences lues dans la portée du tenant (RLS), bornées à {@link ReferentielBorne#MAXIMUM} lignes. */
@Component
public class CoPresencesAdaptateur implements CoPresences {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public CoPresencesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @ReferentielBorne
    public List<CoPresenceVue> coPresences(LocataireId locataire, String patientIndex, Periode periode) {
        portee.appliquer(locataire);
        return jdbc.sql(CoPresencesSql.CO_PRESENCES).param("locataire", locataire.valeur()).param("patient", UUID.fromString(patientIndex))
                .param("debut", periode.debut()).param("fin", periode.fin()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> new CoPresenceVue(ligne.getObject("patient_id", UUID.class),
                        ligne.getObject("installation_id", UUID.class), ligne.getObject("unite_id", UUID.class),
                        ligne.getTimestamp("debut").toLocalDateTime(), ligne.getTimestamp("fin").toLocalDateTime())).list();
    }
}
