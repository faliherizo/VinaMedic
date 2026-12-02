package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.RepriseLecture;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.RepriseVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.RepriseLigneMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PharmacieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Journal des reprises en SQL (CQRS, ADR 0003) : trois requêtes bornées par page (existence, total, page), dans la portée du tenant. */
@Repository
public class RepriseLectureAdaptateur implements RepriseLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public RepriseLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Page<RepriseVue>> lister(LocataireId locataire, AntimicrobienId id, Pagination pagination) {
        portee.appliquer(locataire);
        boolean existe = jdbc.sql(PharmacieSql.EXISTE).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query(Boolean.class).single();
        if (!existe) {
            return Optional.empty();
        }
        long total = jdbc.sql(PharmacieSql.REPRISES_TOTAL).param("locataire", locataire.valeur()).param("id", id.valeur())
                .query(Long.class).single();
        return Optional.of(new Page<>(jdbc.sql(PharmacieSql.REPRISES_PAGE).param("locataire", locataire.valeur())
                .param("id", id.valeur()).param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query(RepriseLigneMappeur.REPRISE).list(), pagination.page(), pagination.taille(), total));
    }
}
