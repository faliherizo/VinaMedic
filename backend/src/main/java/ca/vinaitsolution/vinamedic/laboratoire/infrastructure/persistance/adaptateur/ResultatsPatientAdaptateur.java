package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.ResultatsPatient;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.CulturePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.MesurePublieeVue;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.PeriodeResultatsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.sql.ResultatsPatientSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Port publié de la ligne du temps (VM-08) en SQL (justification dans {@link ResultatsPatientSql}) : cultures en deux requêtes (versions courantes de la période, puis toutes leurs
 * versions), mesures en une ; un usager mal formé vaut « aucun », une limite hors bornes est ramenée aux bornes, une ligne de plus
 * que la limite est lue pour refuser explicitement ({@link HistoriqueTropVolumineux}) plutôt que tronquer.
 */
@Repository
public class ResultatsPatientAdaptateur implements ResultatsPatient {

    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    /** Culture lue, avant la jointure de ses versions. */
    private record Courante(UUID resultat, UUID typeSpecimen, LocalDateTime preleveLe) {
    }

    /** Version lue, rattachée à son résultat. */
    private record VersionLue(UUID resultat, CulturePublieeVue.Version version) {
    }

    public ResultatsPatientAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CulturePublieeVue> cultures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite) {
        if (!estUuid(patientId)) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<Courante> courantes = exigerLaLimite(limite, lire(ResultatsPatientSql.CULTURES, locataire, patientId, periode)
                .param("limite", borner(limite) + 1).query((ligne, rang) -> new Courante(ligne.getObject("resultat_id", UUID.class),
                        ligne.getObject("type_specimen_id", UUID.class), ligne.getTimestamp("preleve_le").toLocalDateTime()))
                .list());
        if (courantes.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<CulturePublieeVue.Version>> versions = jdbc.sql(ResultatsPatientSql.VERSIONS)
                .param("locataire", locataire.valeur()).param("ids", courantes.stream().map(Courante::resultat).toList())
                .query((ligne, rang) -> version(ligne)).list().stream()
                .collect(Collectors.groupingBy(VersionLue::resultat, Collectors.mapping(VersionLue::version, Collectors.toList())));
        return courantes.stream().map(courante -> new CulturePublieeVue(courante.resultat(), courante.typeSpecimen(),
                courante.preleveLe(), versions.getOrDefault(courante.resultat(), List.of()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MesurePublieeVue> mesures(LocataireId locataire, String patientId, PeriodeResultatsVue periode, int limite) {
        if (!estUuid(patientId)) {
            return List.of();
        }
        portee.appliquer(locataire);
        return exigerLaLimite(limite, lire(ResultatsPatientSql.MESURES, locataire, patientId, periode)
                .param("limite", borner(limite) + 1).query((ligne, rang) -> mesure(ligne)).list());
    }

    /** Lecture de l'usager sur la période ; l'appelant y ajoute la limite (une ligne de plus que demandé). */
    private JdbcClient.StatementSpec lire(String sql, LocataireId locataire, String patientId, PeriodeResultatsVue periode) {
        return jdbc.sql(sql).param("locataire", locataire.valeur()).param("patient", UUID.fromString(patientId))
                .param("debut", periode.debut()).param("fin", periode.fin())
                .param("recuDebut", periode.recuDebut().atOffset(ZoneOffset.UTC))
                .param("recuFin", periode.recuFin().atOffset(ZoneOffset.UTC));
    }

    private static <T> List<T> exigerLaLimite(int limite, List<T> lus) {
        if (lus.size() > borner(limite)) {
            throw new HistoriqueTropVolumineux();
        }
        return lus;
    }

    private static VersionLue version(ResultSet ligne) throws SQLException {
        UUID[] organismes = (UUID[]) ligne.getArray("organismes").getArray();
        return new VersionLue(ligne.getObject("resultat_id", UUID.class), new CulturePublieeVue.Version(ligne.getInt("rang") + 1,
                ligne.getString("statut"), ligne.getTimestamp("recu_le").toInstant(), Arrays.asList(organismes)));
    }

    private static MesurePublieeVue mesure(ResultSet ligne) throws SQLException {
        ValeurMesuree valeur = new ValeurMesuree(ligne.getString("valeur"));
        return new MesurePublieeVue(ligne.getObject("resultat_id", UUID.class), UUID.fromString(ligne.getString("analyse")),
                valeur.valeur(), valeur.nombre(), Optional.ofNullable(ligne.getString("unite")), ligne.getString("statut"),
                ligne.getTimestamp("preleve_le").toLocalDateTime());
    }

    private static boolean estUuid(String texte) {
        return texte != null && UUID_TEXTE.matcher(texte).matches();
    }

    private static int borner(int limite) {
        return Math.clamp(limite, 1, LIMITE_MAXIMALE);
    }
}
