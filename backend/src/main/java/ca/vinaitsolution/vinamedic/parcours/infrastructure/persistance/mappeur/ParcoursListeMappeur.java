package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Ligne de la liste des séjours (ST-16 a) → vue ; le diagnostic n'est pas lu (il n'est pas affiché dans une liste). */
public final class ParcoursListeMappeur {

    private ParcoursListeMappeur() {
    }

    public static SejourListeVue sejour(ResultSet ligne) throws SQLException {
        String medecinNom = ligne.getString("medecin_nom");
        return new SejourListeVue(ligne.getObject("id", UUID.class), ligne.getObject("patient_id", UUID.class), ligne.getString("numero_visite"),
                ligne.getTimestamp("admis_le").toLocalDateTime(), Optional.ofNullable(ligne.getTimestamp("sorti_le")).map(Timestamp::toLocalDateTime),
                ligne.getLong("duree_jours"), new CliniqueVue(Optional.ofNullable(ligne.getString("medecin_code"))
                .map(code -> new CliniqueVue.MedecinVue(code, medecinNom == null ? "" : medecinNom)),
                code(ligne.getString("specialite_systeme"), ligne.getString("specialite_code")),
                code(ligne.getString("raison_systeme"), ligne.getString("raison_code")), Optional.empty()),
                new SejourListeVue.ProfilVue(Optional.ofNullable(ligne.getString("sexe_code")),
                        Optional.ofNullable(ligne.getObject("age_admission", Integer.class))));
    }

    private static Optional<CliniqueVue.CodeVue> code(String systeme, String code) {
        return Optional.ofNullable(code).map(valeur -> new CliniqueVue.CodeVue(systeme == null ? "" : systeme, valeur, Map.of()));
    }
}
