package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeSurveillanceVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL des lectures → vues ; la quantité est normalisée par son objet valeur (14.0000 se lit 14). */
public final class PharmacieLigneMappeur {

    private PharmacieLigneMappeur() {
    }

    public static AntimicrobienPublieVue antimicrobien(ResultSet ligne) throws SQLException {
        Libelles libelles = Libelles.de(ligne.getString("libelle_fr"), Optional.ofNullable(ligne.getString("libelle_en")));
        String codeAtc = ligne.getString("code_atc");
        return new AntimicrobienPublieVue(ligne.getObject("id", UUID.class), ligne.getString("code"), libelles.parLangue(),
                ligne.getString("abreviation"), codeAtc, new CodeAtc(codeAtc).classe());
    }

    public static DddVue ddd(ResultSet ligne) throws SQLException {
        return new DddVue(ligne.getString("voie"), new QuantiteDdd(ligne.getBigDecimal("quantite")).valeur(),
                ligne.getString("unite"), ligne.getObject("effet_du", LocalDate.class));
    }

    public static PeriodeSurveillanceVue periode(ResultSet ligne) throws SQLException {
        return new PeriodeSurveillanceVue(ligne.getObject("debut", LocalDate.class),
                Optional.ofNullable(ligne.getObject("fin", LocalDate.class)));
    }
}
