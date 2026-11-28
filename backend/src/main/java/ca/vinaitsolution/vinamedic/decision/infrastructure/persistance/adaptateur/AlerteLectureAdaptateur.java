package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.LocalDate;
import java.util.Optional;

/** Liste et lecture des alertes en SQL (CQRS, ADR 0003) : deux requêtes par page (total, page), index {@code alerte_liste_ix}. */
@Repository
public class AlerteLectureAdaptateur implements AlerteLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final DecisionLigneMappeur mappeur;

    public AlerteLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, DecisionLigneMappeur mappeur) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AlerteVue> lister(LocataireId locataire, CriteresAlertes criteres) {
        portee.appliquer(locataire);
        long total = filtrer(jdbc.sql(DecisionSql.TOTAL_ALERTES), locataire, criteres).query(Long.class).single();
        var page = filtrer(jdbc.sql(DecisionSql.PAGE_ALERTES), locataire, criteres)
                .param("taille", criteres.pagination().taille()).param("decalage", criteres.pagination().decalage())
                .query((ligne, rang) -> mappeur.alerte(ligne)).list();
        return new Page<>(page, criteres.pagination().page(), criteres.pagination().taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlerteVue> parId(LocataireId locataire, AlerteId id, LocalDate jour) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionSql.ALERTE).param("locataire", locataire.valeur()).param("id", id.valeur()).param("jour", jour)
                .query((ligne, rang) -> mappeur.alerte(ligne)).optional();
    }

    private static JdbcClient.StatementSpec filtrer(JdbcClient.StatementSpec requete, LocataireId locataire,
                                                    CriteresAlertes criteres) {
        return requete.param("locataire", locataire.valeur())
                .param("etat", criteres.etat().map(EtatAlerte::name).orElse(null), Types.VARCHAR)
                .param("priorite", criteres.priorite().orElse(null), Types.VARCHAR)
                .param("nouvellesDuJour", criteres.nouvellesDuJour()).param("jour", criteres.jour())
                .param("patient", criteres.patient().map(PatientRef::valeur).orElse(null), Types.OTHER);
    }
}
