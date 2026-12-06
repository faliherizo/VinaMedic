package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.critere.CriteresAlertes;
import ca.vinaitsolution.vinamedic.decision.application.port.AlerteLecture;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.FiltresAlertes;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Types;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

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
        FiltresAlertes filtres = criteres.filtres();
        return requete.param("locataire", locataire.valeur())
                .param("etats", filtres.etats().stream().map(EtatAlerte::name).sorted().toArray(String[]::new))
                .param("priorites", filtres.priorites().stream().sorted().toArray(String[]::new))
                .param("regles", filtres.regles().stream().sorted().toArray(String[]::new))
                .param("nouvellesDuJour", criteres.nouvellesDuJour()).param("jour", criteres.jour())
                .param("patient", criteres.patient().map(PatientRef::valeur).orElse(null), Types.OTHER)
                .param("restreintUsagers", criteres.parmiUsagers().isPresent())
                .param("usagers", criteres.parmiUsagers().orElse(Set.of()).stream().map(usager -> usager.valeur().toString()).toArray(String[]::new));
    }
}
