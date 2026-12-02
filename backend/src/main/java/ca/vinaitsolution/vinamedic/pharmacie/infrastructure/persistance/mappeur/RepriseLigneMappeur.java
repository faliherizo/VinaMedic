package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

/** Ligne du journal des reprises → entrée lue ; l'auteur reste un sujet jusqu'à ce que le gestionnaire le nomme. */
public final class RepriseLigneMappeur {

    public static final RowMapper<RepriseVue> REPRISE = (ligne, rang) -> new RepriseVue(ligne.getString("nature"),
            Optional.ofNullable(ligne.getString("voie")), ligne.getObject("date_effet", LocalDate.class),
            new RepriseVue.Changement(ddd(ligne, "avant"), ddd(ligne, "apres"),
                    Optional.ofNullable(ligne.getObject("fin_avant", LocalDate.class))),
            new RepriseVue.Trace(ligne.getString("motif"), Optional.of(ligne.getString("auteur")),
                    ligne.getObject("le", OffsetDateTime.class).toInstant()));

    private RepriseLigneMappeur() {
    }

    /** DDD avant ou après : absente si la quantité de ce côté l'est (annulation : aucun « après » ; retrait : aucune DDD). */
    private static Optional<DddVue> ddd(ResultSet ligne, String cote) throws SQLException {
        BigDecimal quantite = ligne.getBigDecimal("quantite_" + cote);
        return quantite == null ? Optional.empty() : Optional.of(new DddVue(ligne.getString("voie"), new QuantiteDdd(quantite).valeur(),
                ligne.getString("unite_" + cote), ligne.getObject("date_effet", LocalDate.class)));
    }
}
