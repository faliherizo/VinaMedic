package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresChirurgies;
import ca.vinaitsolution.vinamedic.decision.application.port.ChirurgieLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.ProphylaxiePersistanceMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.ProphylaxieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.Optional;

/**
 * Liste et lecture des cas chirurgicaux en SQL (CQRS, ADR 0003) : deux requêtes par page (total, page), index
 * {@code chirurgie_patient_ix} pour un usager, {@code chirurgie_incision_ix} pour une période.
 */
@Repository
public class ChirurgieLectureAdaptateur implements ChirurgieLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public ChirurgieLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ChirurgieVue> lister(LocataireId locataire, CriteresChirurgies criteres) {
        portee.appliquer(locataire);
        long total = filtrer(jdbc.sql(ProphylaxieSql.TOTAL), locataire, criteres).query(Long.class).single();
        var elements = filtrer(jdbc.sql(ProphylaxieSql.PAGE), locataire, criteres)
                .param("taille", criteres.pagination().taille()).param("decalage", criteres.pagination().decalage())
                .query((ligne, rang) -> ProphylaxiePersistanceMappeur.vue(ligne)).list();
        return new Page<>(elements, criteres.pagination().page(), criteres.pagination().taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ChirurgieVue> lire(LocataireId locataire, ChirurgieId id) {
        portee.appliquer(locataire);
        return jdbc.sql(ProphylaxieSql.PAR_ID).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> ProphylaxiePersistanceMappeur.vue(ligne)).optional();
    }

    private static JdbcClient.StatementSpec filtrer(JdbcClient.StatementSpec requete, LocataireId locataire,
                                                    CriteresChirurgies criteres) {
        return requete.param("locataire", locataire.valeur())
                .param("patient", criteres.patient().map(PatientRef::valeur).orElse(null), Types.OTHER)
                .param("du", criteres.du().orElse(null), Types.DATE)
                .param("au", criteres.au().orElse(null), Types.DATE);
    }
}
