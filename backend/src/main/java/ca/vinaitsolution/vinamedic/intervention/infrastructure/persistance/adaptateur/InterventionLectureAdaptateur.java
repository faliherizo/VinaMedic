package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.intervention.application.critere.CriteresInterventions;
import ca.vinaitsolution.vinamedic.intervention.application.port.InterventionLecture;
import ca.vinaitsolution.vinamedic.intervention.application.vue.EntreeInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionResumeVue;
import ca.vinaitsolution.vinamedic.intervention.application.vue.InterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.InterventionLigneMappeur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql.InterventionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.util.List;
import java.util.Optional;

/** Liste et lecture des interventions en SQL (CQRS, ADR 0003) : deux requêtes par page (total, page), deux par intervention. */
@Repository
public class InterventionLectureAdaptateur implements InterventionLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final InterventionLigneMappeur mappeur;

    public InterventionLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, InterventionLigneMappeur mappeur) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InterventionResumeVue> lister(LocataireId locataire, CriteresInterventions criteres, Pagination pagination) {
        portee.appliquer(locataire);
        long total = filtrer(jdbc.sql(InterventionSql.TOTAL), locataire, criteres).query(Long.class).single();
        List<InterventionResumeVue> page = filtrer(jdbc.sql(InterventionSql.PAGE), locataire, criteres)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> mappeur.resume(ligne)).list();
        return new Page<>(page, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<InterventionVue> parId(LocataireId locataire, InterventionId id) {
        portee.appliquer(locataire);
        return jdbc.sql(InterventionSql.INTERVENTION).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> mappeur.resume(ligne)).optional()
                .map(resume -> new InterventionVue(resume, entrees(locataire, id)));
    }

    private List<EntreeInterventionVue> entrees(LocataireId locataire, InterventionId id) {
        return jdbc.sql(InterventionSql.ENTREES).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> mappeur.entree(ligne)).list();
    }

    private static JdbcClient.StatementSpec filtrer(JdbcClient.StatementSpec requete, LocataireId locataire,
                                                    CriteresInterventions criteres) {
        return requete.param("locataire", locataire.valeur())
                .param("patient", criteres.patient().orElse(null), Types.OTHER)
                .param("type", criteres.type().orElse(null), Types.VARCHAR)
                .param("resultat", criteres.resultat().orElse(null), Types.VARCHAR)
                .param("enAttente", criteres.estEnAttente());
    }
}
