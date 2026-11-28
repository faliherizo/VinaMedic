package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.BoiteDepistage;
import ca.vinaitsolution.vinamedic.decision.application.vue.UsagerADepisterVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionEcritureSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Boîte du dépistage en SQL (ADR 0048), dans la portée du tenant : l'inscription rejoint la transaction de la réception (aucune
 * seconde connexion) ; la réservation, le retrait et l'échec sont des écritures courtes, conditionnelles à la séquence lue.
 */
@Repository
public class BoiteDepistageAdaptateur implements BoiteDepistage {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public BoiteDepistageAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void inscrire(LocataireId locataire, PatientRef patient, LocalDate jourDonnee, Instant le) {
        portee.appliquer(locataire);
        jdbc.sql(DecisionEcritureSql.SUIVRE).param("locataire", locataire.valeur()).param("patient", patient.valeur())
                .param("jour", jourDonnee).update();
        jdbc.sql(DecisionEcritureSql.INSCRIRE).param("locataire", locataire.valeur()).param("patient", patient.valeur())
                .param("cause", EVENEMENT).param("le", Timestamp.from(le)).update();
    }

    @Override
    @Transactional
    public int inscrireSuivis(LocataireId locataire, LocalDate depuis, Instant le) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionEcritureSql.INSCRIRE_SUIVIS).param("locataire", locataire.valeur()).param("depuis", depuis)
                .param("cause", PASSAGE_QUOTIDIEN).param("le", Timestamp.from(le)).update();
    }

    @Override
    @Transactional
    public int inscrireReportsEchus(LocataireId locataire, LocalDate jour, Instant le) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionEcritureSql.INSCRIRE_REPORTS_ECHUS).param("locataire", locataire.valeur()).param("jour", jour)
                .param("cause", REPORT_ECHU).param("le", Timestamp.from(le)).update();
    }

    @Override
    @Transactional
    public List<UsagerADepisterVue> reserver(LocataireId locataire, Reservation reservation) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionEcritureSql.RESERVER).param("locataire", locataire.valeur())
                .param("maintenant", Timestamp.from(reservation.maintenant()))
                .param("jusqua", Timestamp.from(reservation.maintenant().plus(reservation.duree())))
                .param("essaisMaximum", reservation.essaisMaximum()).param("lot", reservation.lot())
                .query((ligne, rang) -> new UsagerADepisterVue(locataire, new PatientRef(ligne.getObject(1, UUID.class)),
                        ligne.getString(2), ligne.getLong(3), ligne.getInt(4))).list();
    }

    @Override
    @Transactional
    public boolean retirer(UsagerADepisterVue usager) {
        portee.appliquer(usager.locataire());
        int retires = jdbc.sql(DecisionEcritureSql.RETIRER).param("locataire", usager.locataire().valeur())
                .param("patient", usager.patient().valeur()).param("sequence", usager.sequence()).update();
        if (retires == 0) {
            liberer(usager);
        }
        return retires > 0;
    }

    @Override
    @Transactional
    public int echouer(UsagerADepisterVue usager, Instant prochainEssai, String erreur) {
        portee.appliquer(usager.locataire());
        List<Integer> essais = jdbc.sql(DecisionEcritureSql.ECHOUER).param("locataire", usager.locataire().valeur())
                .param("patient", usager.patient().valeur()).param("sequence", usager.sequence())
                .param("prochain", Timestamp.from(prochainEssai)).param("erreur", erreur).query(Integer.class).list();
        if (essais.isEmpty()) {
            liberer(usager);
            return 0;
        }
        return essais.getFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public long profondeur(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionEcritureSql.PROFONDEUR).param("locataire", locataire.valeur()).query(Long.class).single();
    }

    private void liberer(UsagerADepisterVue usager) {
        jdbc.sql(DecisionEcritureSql.LIBERER).param("locataire", usager.locataire().valeur())
                .param("patient", usager.patient().valeur()).update();
    }
}
