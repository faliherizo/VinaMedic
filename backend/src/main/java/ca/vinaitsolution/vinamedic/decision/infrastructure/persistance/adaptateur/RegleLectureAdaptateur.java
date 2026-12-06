package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.RegleLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.CodeRegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur.EnteteRegle;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur.LigneVersion;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Règles et leurs versions en SQL (CQRS) : trois requêtes par page (total, règles, versions de la page). */
@Repository
public class RegleLectureAdaptateur implements RegleLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final DecisionLigneMappeur mappeur;

    public RegleLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee, DecisionLigneMappeur mappeur) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<RegleVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        long total = jdbc.sql(DecisionSql.TOTAL_REGLES).param("locataire", locataire.valeur()).query(Long.class).single();
        List<EnteteRegle> entetes = jdbc.sql(DecisionSql.PAGE_REGLES).param("locataire", locataire.valeur())
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> mappeur.entete(ligne)).list();
        List<LigneVersion> versions = versions(locataire, entetes.stream().map(EnteteRegle::id).toList());
        return new Page<>(entetes.stream().map(entete -> DecisionLigneMappeur.regle(entete, versions)).toList(), pagination.page(),
                pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegleVue> parId(LocataireId locataire, RegleId id) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionSql.REGLE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query((ligne, rang) -> mappeur.entete(ligne)).optional()
                .map(entete -> DecisionLigneMappeur.regle(entete, versions(locataire, List.of(entete.id()))));
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<CodeRegleVue> codes(LocataireId locataire) {
        portee.appliquer(locataire);
        return jdbc.sql(DecisionSql.CODES_REGLES).param("locataire", locataire.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> mappeur.entete(ligne)).list().stream()
                .map(entete -> new CodeRegleVue(entete.code(), entete.libelles())).toList();
    }

    private List<LigneVersion> versions(LocataireId locataire, List<UUID> regles) {
        if (regles.isEmpty()) {
            return List.of();
        }
        return jdbc.sql(DecisionSql.VERSIONS).param("locataire", locataire.valeur()).param("ids", regles)
                .query((ligne, rang) -> mappeur.version(ligne)).list();
    }
}
