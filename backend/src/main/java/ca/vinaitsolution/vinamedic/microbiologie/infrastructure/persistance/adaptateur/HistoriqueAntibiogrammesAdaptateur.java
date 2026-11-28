package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.HistoriqueAntibiogrammes;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammePublieVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PeriodePrelevementVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreIsolatsVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.HistoriqueTropVolumineux;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologieLigneMappeur.LigneSensibilite;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur.MicrobiologieLigneMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.sql.MicrobiologieSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Port publié des antibiogrammes (VM-05) en SQL : deux requêtes (versions courantes de la période, puis leurs lignes) quel que soit
 * le nombre d'antibiogrammes ; un identifiant mal formé vaut « aucun résultat », une limite hors bornes est ramenée aux bornes ;
 * plus d'antibiogrammes que la limite : {@link HistoriqueTropVolumineux} (l'appelant réduit la période).
 */
@Repository
public class HistoriqueAntibiogrammesAdaptateur implements HistoriqueAntibiogrammes {

    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    /** Version courante lue, avant jointure de ses lignes. */
    private record Courante(UUID antibiogramme, UUID resultat, UUID patient, Optional<UUID> sejour, UUID installation,
                            UUID organisme, UUID typeSpecimen, String statut, int version, LocalDateTime preleveLe) {
    }

    public HistoriqueAntibiogrammesAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AntibiogrammePublieVue> duPatient(LocataireId locataire, String patientId, PeriodePrelevementVue periode,
                                                  int limite) {
        if (!estUuid(patientId)) {
            return List.of();
        }
        portee.appliquer(locataire);
        return publier(locataire, limite, jdbc.sql(MicrobiologieSql.COURANTES_DU_PATIENT).param("locataire", locataire.valeur())
                .param("patient", UUID.fromString(patientId)).param("debut", periode.debut()).param("fin", periode.fin())
                .param("limite", borner(limite) + 1).query((ligne, rang) -> courante(ligne)).list());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AntibiogrammePublieVue> isolatsTestes(LocataireId locataire, PerimetreIsolatsVue perimetre, int limite) {
        boolean estMalForme = perimetre.installationId().filter(texte -> !estUuid(texte)).isPresent()
                || perimetre.typeSpecimenId().filter(texte -> !estUuid(texte)).isPresent();
        if (estMalForme) {
            return List.of();
        }
        portee.appliquer(locataire);
        return publier(locataire, limite, jdbc.sql(MicrobiologieSql.COURANTES_DU_PERIMETRE).param("locataire", locataire.valeur())
                .param("debut", perimetre.periode().debut()).param("fin", perimetre.periode().fin())
                .param("installation", perimetre.installationId().orElse(null), Types.VARCHAR)
                .param("specimen", perimetre.typeSpecimenId().orElse(null), Types.VARCHAR).param("limite", borner(limite) + 1)
                .query((ligne, rang) -> courante(ligne)).list());
    }

    /** Une ligne de plus que la limite est lue : la dépasser est une erreur explicite, jamais une troncature silencieuse. */
    private List<AntibiogrammePublieVue> publier(LocataireId locataire, int limite, List<Courante> courantes) {
        if (courantes.size() > borner(limite)) {
            throw new HistoriqueTropVolumineux();
        }
        List<UUID> ids = courantes.stream().map(Courante::antibiogramme).toList();
        List<LigneSensibilite> sensibilites = ids.isEmpty() ? List.of() : jdbc.sql(MicrobiologieSql.SENSIBILITES)
                .param("locataire", locataire.valeur()).param("ids", ids)
                .query((ligne, rang) -> MicrobiologieLigneMappeur.sensibilite(ligne)).list();
        return courantes.stream().map(courante -> new AntibiogrammePublieVue(courante.antibiogramme(), courante.resultat(),
                courante.patient(), courante.sejour(), courante.installation(), courante.organisme(), courante.typeSpecimen(),
                courante.statut(), courante.version(), courante.preleveLe(),
                MicrobiologieLigneMappeur.de(sensibilites, courante.antibiogramme(), courante.version()))).toList();
    }

    private static Courante courante(ResultSet ligne) throws SQLException {
        return new Courante(ligne.getObject("id", UUID.class), ligne.getObject("resultat_id", UUID.class),
                ligne.getObject("patient_id", UUID.class), Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)),
                ligne.getObject("installation_id", UUID.class), ligne.getObject("organisme_id", UUID.class),
                ligne.getObject("type_specimen_id", UUID.class), ligne.getString("statut"), ligne.getInt("numero"),
                ligne.getTimestamp("preleve_le").toLocalDateTime());
    }

    private static boolean estUuid(String texte) {
        return texte != null && UUID_TEXTE.matcher(texte).matches();
    }

    private static int borner(int limite) {
        return Math.clamp(limite, 1, LIMITE_MAXIMALE);
    }
}
