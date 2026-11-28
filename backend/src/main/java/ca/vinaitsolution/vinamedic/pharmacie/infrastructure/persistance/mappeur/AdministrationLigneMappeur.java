package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL → vues des administrations ; l'état se déduit de la nature de la ligne qui clôt (aucune : en vigueur). */
public final class AdministrationLigneMappeur {

    static final String EN_VIGUEUR = "EN_VIGUEUR";
    static final String REMPLACEE = "REMPLACEE";
    static final String ANNULEE = "ANNULEE";

    private AdministrationLigneMappeur() {
    }

    public static AdministrationVue administration(ResultSet ligne) throws SQLException {
        Libelles libelles = Libelles.de(ligne.getString("libelle_fr"), Optional.ofNullable(ligne.getString("libelle_en")));
        AdministrationVue.Molecule molecule = new AdministrationVue.Molecule(ligne.getObject("antimicrobien_id", UUID.class),
                ligne.getString("code"), ligne.getString("abreviation"), libelles.parLangue());
        return new AdministrationVue(ligne.getObject("id", UUID.class), molecule, quantite(ligne.getBigDecimal("quantite")),
                ligne.getString("unite"), ligne.getString("voie"), instant(ligne), ligne.getObject("jour", LocalDate.class),
                Optional.ofNullable(ligne.getString("frequence")), Optional.ofNullable(ligne.getString("ordonnance_source")),
                ligne.getString("identifiant_source"), Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)),
                etat(ligne.getString("action_cloture")), ligne.getTimestamp("recue_le").toInstant());
    }

    public static AdministrationPublieeVue publiee(ResultSet ligne) throws SQLException {
        return new AdministrationPublieeVue(ligne.getObject("id", UUID.class),
                Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)), ligne.getString("antimicrobien_code"),
                quantite(ligne.getBigDecimal("quantite")), ligne.getString("unite"), ligne.getString("voie"), instant(ligne),
                ligne.getObject("jour", LocalDate.class), Optional.ofNullable(ligne.getString("frequence")));
    }

    public static ConsommationJourVue consommation(ResultSet ligne) throws SQLException {
        return new ConsommationJourVue(ligne.getObject("jour", LocalDate.class), ligne.getString("antimicrobien_code"),
                ligne.getString("voie"), ligne.getString("unite"), total(ligne.getBigDecimal("quantite_totale")),
                ligne.getInt("nombre"));
    }

    /** Une somme n'est pas bornée comme une dose : seulement débarrassée des zéros de fin, jamais en notation scientifique. */
    static BigDecimal total(BigDecimal somme) {
        BigDecimal reduite = somme.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }

    /** Nature de la ligne qui clôt → état affiché ; {@code null} : rien ne la clôt. */
    static String etat(String actionCloture) {
        if (actionCloture == null) {
            return EN_VIGUEUR;
        }
        return "ANNULATION".equals(actionCloture) ? ANNULEE : REMPLACEE;
    }

    private static BigDecimal quantite(BigDecimal valeur) {
        return new QuantiteAdministree(valeur).valeur();
    }

    private static LocalDateTime instant(ResultSet ligne) throws SQLException {
        Timestamp administree = ligne.getTimestamp("administree_le");
        return administree.toLocalDateTime();
    }
}
