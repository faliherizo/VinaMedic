package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.intervention.application.vue.AuteurVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import org.springframework.stereotype.Component;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL → vues de lecture (auteurs en sujets, valeurs en codes : habillées par l'application). */
@Component
public class InterventionLigneMappeur {

    public InterventionResumeVue resume(ResultSet ligne) throws SQLException {
        return new InterventionResumeVue(ligne.getObject("id", UUID.class), ligne.getObject("patient_id", UUID.class),
                Optional.ofNullable(ligne.getObject("alerte_id", UUID.class)), ligne.getDate("du").toLocalDate(),
                new InterventionResumeVue.Etat(ValeurInterventionVue.inconnue(ligne.getString("type_code")),
                        Optional.ofNullable(ligne.getString("resultat_code")).map(ValeurInterventionVue::inconnue),
                        ligne.getString("recommandation")),
                new InterventionResumeVue.Consignation(ligne.getTimestamp("consignee_le").toInstant(), AuteurVue.lu(ligne.getString("consignee_par"))),
                Optional.ofNullable(ligne.getDate("dernier_suivi_du")).map(Date::toLocalDate), ligne.getInt("entrees"),
                ligne.getLong("version"));
    }

    public EntreeInterventionVue entree(ResultSet ligne) throws SQLException {
        return new EntreeInterventionVue(ligne.getInt("rang"), ligne.getString("nature"), ligne.getDate("datee").toLocalDate(),
                ligne.getTimestamp("le").toInstant(), AuteurVue.lu(ligne.getString("par")),
                Optional.ofNullable(ligne.getString("type_code")).map(ValeurInterventionVue::inconnue),
                Optional.ofNullable(ligne.getString("resultat_code")).map(ValeurInterventionVue::inconnue),
                Optional.ofNullable(ligne.getString("texte")), Optional.ofNullable(ligne.getString("motif")));
    }
}
