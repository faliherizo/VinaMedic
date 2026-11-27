package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.parcours.application.vue.ReadmissionVue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

/** Ligne de réadmission (ST-18) → vue ; l'écart est compté en jours entiers entre la sortie et la réadmission. */
public final class ReadmissionMappeur {

    private ReadmissionMappeur() {
    }

    public static ReadmissionVue readmission(ResultSet ligne) throws SQLException {
        LocalDateTime sortie = ligne.getTimestamp("sorti_le").toLocalDateTime();
        LocalDateTime readmission = ligne.getTimestamp("admis_le").toLocalDateTime();
        return new ReadmissionVue(ligne.getObject("sejour_index", UUID.class), ligne.getString("numero_visite"), sortie,
                ligne.getObject("patient_id", UUID.class), Optional.of(ligne.getObject("sejour_readmission", UUID.class)),
                Optional.of(ligne.getObject("installation_id", UUID.class)), readmission, ChronoUnit.DAYS.between(sortie.toLocalDate(), readmission.toLocalDate()));
    }
}
