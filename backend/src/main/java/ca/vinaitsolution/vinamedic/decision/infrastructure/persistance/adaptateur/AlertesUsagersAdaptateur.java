package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.application.port.AlertesUsagers;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionLigneMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Port publié des alertes (VM-09, VM-12) en SQL. Un identifiant mal formé vaut « aucune » ; « nouvelle du jour » n'est pas
 * publiée (les modules appelants lisent l'état), d'où un jour neutre dans la requête commune.
 */
@Repository
public class AlertesUsagersAdaptateur implements AlertesUsagers {

    private static final LocalDate JOUR_NEUTRE = LocalDate.EPOCH;
    private static final Pattern FORME_UUID = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final DecisionLigneMappeur mappeur;

    public AlertesUsagersAdaptateur(JdbcClient jdbc, PorteeLocataire portee, DecisionLigneMappeur mappeur) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.mappeur = mappeur;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AlertePublieeVue> ouvertes(LocataireId locataire, String patientId, Pagination pagination) {
        Optional<UUID> patient = uuid(patientId);
        if (patient.isEmpty()) {
            return new Page<>(List.of(), pagination.page(), pagination.taille(), 0);
        }
        portee.appliquer(locataire);
        long total = jdbc.sql(DecisionSql.TOTAL_OUVERTES).param("locataire", locataire.valeur()).param("patient", patient.get())
                .query(Long.class).single();
        var page = jdbc.sql(DecisionSql.PAGE_OUVERTES).param("locataire", locataire.valeur()).param("patient", patient.get())
                .param("jour", JOUR_NEUTRE).param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> DecisionLigneMappeur.publiee(mappeur.alerte(ligne))).list();
        return new Page<>(page, pagination.page(), pagination.taille(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlertePublieeVue> parId(LocataireId locataire, String alerteId) {
        Optional<UUID> id = uuid(alerteId);
        if (id.isEmpty()) {
            return Optional.empty();
        }
        portee.appliquer(locataire);
        return jdbc.sql(DecisionSql.ALERTE).param("locataire", locataire.valeur()).param("id", id.get()).param("jour", JOUR_NEUTRE)
                .query((ligne, rang) -> DecisionLigneMappeur.publiee(mappeur.alerte(ligne))).optional();
    }

    private static Optional<UUID> uuid(String texte) {
        if (texte == null || !FORME_UUID.matcher(texte).matches()) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(texte));
    }
}
