package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.ActesChirurgicaux;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.ProphylaxieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Chirurgies non annulées en SQL (VM-11) : celles d'un usager pour le contexte du dépistage, celles d'une période pour la
 * conformité ; une ligne de plus que la limite est lue pour signaler un dépassement sans tronquer en silence.
 */
@Repository
public class ActesChirurgicauxAdaptateur implements ActesChirurgicaux {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ActesChirurgicauxAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActeChirurgical> recents(LocataireId locataire, PatientRef patient, LocalDate du, LocalDate au) {
        portee.appliquer(locataire);
        return jdbc.sql(ProphylaxieSql.RECENTES).param("locataire", locataire.valeur()).param("patient", patient.valeur(), Types.OTHER)
                .param("du", du, Types.DATE).param("au", au, Types.DATE).param("limite", ACTES_MAXIMUM)
                .query((ligne, rang) -> new ActeChirurgical(new ChirurgieId(ligne.getObject("id", UUID.class)),
                        ligne.getString("type_code"), ligne.getTimestamp("incision_le").toLocalDateTime(),
                        ligne.getTimestamp("fin_le").toLocalDateTime())).list();
    }

    @Override
    @Transactional(readOnly = true)
    public LotCasChirurgicauxVue dansLaPeriode(LocataireId locataire, LocalDate du, LocalDate au, int limite) {
        portee.appliquer(locataire);
        List<LotCasChirurgicauxVue.CasChirurgical> lus = jdbc.sql(ProphylaxieSql.PERIODE).param("locataire", locataire.valeur())
                .param("du", du, Types.DATE).param("au", au, Types.DATE).param("limite", limite + 1)
                .query((ligne, rang) -> new LotCasChirurgicauxVue.CasChirurgical(ligne.getObject("id", UUID.class),
                        ligne.getObject("patient_id", UUID.class), ligne.getString("type_code"),
                        ligne.getTimestamp("incision_le").toLocalDateTime(), ligne.getTimestamp("fin_le").toLocalDateTime()))
                .list();
        return new LotCasChirurgicauxVue(lus.stream().limit(limite).toList(), lus.size() > limite);
    }
}
