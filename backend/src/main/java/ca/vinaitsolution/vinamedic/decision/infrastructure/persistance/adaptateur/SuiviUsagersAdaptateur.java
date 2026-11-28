package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.SuiviUsagers;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionEcritureSql;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Usagers suivis par le dépistage (ADR 0048), en SQL : inscription idempotente (le jour le plus récent l'emporte). */
@Repository
public class SuiviUsagersAdaptateur implements SuiviUsagers {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public SuiviUsagersAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void suivre(LocataireId locataire, PatientRef patient, LocalDate jourDonnee) {
        portee.appliquer(locataire);
        jdbc.sql(DecisionEcritureSql.SUIVRE).param("locataire", locataire.valeur()).param("patient", patient.valeur())
                .param("jour", jourDonnee).update();
    }

    @Override
    @Transactional(readOnly = true)
    public List<PatientRef> aReevaluer(LocataireId locataire, LocalDate depuis, int limite) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionSql.A_REEVALUER).param("locataire", locataire.valeur()).param("depuis", depuis)
                .param("limite", limite).query(UUID.class).list().stream().map(PatientRef::new).toList();
    }
}
