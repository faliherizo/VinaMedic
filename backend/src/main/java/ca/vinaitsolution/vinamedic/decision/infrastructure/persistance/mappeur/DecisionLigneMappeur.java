package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.decision.application.vue.AlertePublieeVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.AlerteVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.RegleVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRegleVue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL → vues de {@code decision} (CQRS) : aucun agrégat n'est reconstitué ; les JSONB passent par Jackson. */
@Component
public class DecisionLigneMappeur {

    private final DecisionPersistanceMappeur json;

    public DecisionLigneMappeur(DecisionPersistanceMappeur json) {
        this.json = json;
    }

    /** En-tête d'une règle lue ; ses versions s'y ajoutent ({@link #regle}). */
    public record EnteteRegle(UUID id, String code, Map<String, String> libelles, long version) {
    }

    /** Version lue et l'identifiant de sa règle. */
    public record LigneVersion(UUID regle, VersionRegleVue version) {
    }

    public AlerteVue alerte(ResultSet ligne) throws SQLException {
        return new AlerteVue(uuid(ligne, "id"), uuid(ligne, "patient_id"), new AlerteVue.RegleResumeVue(uuid(ligne, "regle_id"),
                ligne.getString("regle_code"), textes(ligne, "libelle_fr", "libelle_en")), ligne.getInt("version_regle"),
                ligne.getString("strategie"), ligne.getString("nature"), ligne.getString("priorite_code"),
                ligne.getInt("priorite_rang"), ligne.getString("etat"), Optional.ofNullable(ligne.getObject("reportee_au",
                LocalDate.class)), ligne.getString("motif_code"), json.lire(ligne.getString("motif_arguments")),
                textes(ligne, "suggestion_fr", "suggestion_en"), ligne.getBoolean("est_nouvelle_du_jour"), instant(ligne, "emise_le"),
                instant(ligne, "constate_le"), ligne.getLong("version"));
    }

    public static AlertePublieeVue publiee(AlerteVue alerte) {
        return new AlertePublieeVue(alerte.id(), alerte.patientId(), alerte.regle().id(), alerte.regle().code(), alerte.strategie(),
                alerte.nature(), alerte.prioriteCode(), alerte.prioriteRang(), alerte.etat(), alerte.motifCode(),
                alerte.motifArguments(), alerte.emiseLe(), alerte.constateLe());
    }

    public EnteteRegle entete(ResultSet ligne) throws SQLException {
        return new EnteteRegle(uuid(ligne, "id"), ligne.getString("code"), textes(ligne, "libelle_fr", "libelle_en"),
                ligne.getLong("version"));
    }

    public LigneVersion version(ResultSet ligne) throws SQLException {
        return new LigneVersion(uuid(ligne, "regle_id"), new VersionRegleVue(ligne.getInt("numero"), ligne.getString("strategie"),
                json.lire(ligne.getString("parametres")), ligne.getString("priorite_code"), ligne.getObject("effet_du", LocalDate.class),
                textes(ligne, "suggestion_fr", "suggestion_en"), ligne.getInt("delai_rearmement_jours"), ligne.getBoolean("est_active"),
                ligne.getString("statut"), Optional.of(ligne.getString("redige_par")), instant(ligne, "redige_le"),
                Optional.ofNullable(ligne.getString("decide_par")),
                Optional.ofNullable(ligne.getObject("decide_le", OffsetDateTime.class)).map(OffsetDateTime::toInstant),
                Optional.ofNullable(ligne.getString("motif_refus")), false));
    }

    public static RegleVue regle(EnteteRegle entete, List<LigneVersion> versions) {
        return new RegleVue(entete.id(), entete.code(), entete.libelles(), entete.version(), versions.stream()
                .filter(version -> version.regle().equals(entete.id())).map(LigneVersion::version).toList());
    }

    private static Map<String, String> textes(ResultSet ligne, String francais, String anglais) throws SQLException {
        return TexteBilingue.de(ligne.getString(francais), Optional.ofNullable(ligne.getString(anglais))).parLangue();
    }

    private static UUID uuid(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, UUID.class);
    }

    private static Instant instant(ResultSet ligne, String colonne) throws SQLException {
        return ligne.getObject(colonne, OffsetDateTime.class).toInstant();
    }
}
