package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeVue;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lignes SQL des lectures vers les vues du module. */
public final class MicrobiologieLigneMappeur {

    private MicrobiologieLigneMappeur() {
    }

    /** Ligne de sensibilité lue, avec l'antibiogramme et la version auxquels elle appartient. */
    public record LigneSensibilite(UUID antibiogramme, int version, AntibiogrammeVue.SensibiliteVue sensibilite) {
    }

    /** Version lue, avec l'antibiogramme auquel elle appartient ; ses lignes sont jointes ensuite. */
    public record LigneVersion(UUID antibiogramme, int numero, String statut, UUID organisme, UUID typeSpecimen,
                               Optional<UUID> sejour, LocalDateTime preleveLe, Instant recuLe) {

        public AntibiogrammeVue.VersionVue vue(List<AntibiogrammeVue.SensibiliteVue> sensibilites) {
            return new AntibiogrammeVue.VersionVue(numero, statut, organisme, typeSpecimen, sejour, preleveLe, recuLe, sensibilites);
        }
    }

    /** Lignes d'une version d'un antibiogramme, dans l'ordre reçu. */
    public static List<AntibiogrammeVue.SensibiliteVue> de(List<LigneSensibilite> lignes, UUID antibiogramme, int version) {
        return lignes.stream().filter(ligne -> ligne.antibiogramme().equals(antibiogramme) && ligne.version() == version)
                .map(LigneSensibilite::sensibilite).toList();
    }

    public static LigneSensibilite sensibilite(ResultSet ligne) throws SQLException {
        return new LigneSensibilite(ligne.getObject("antibiogramme_id", UUID.class), ligne.getInt("numero_version"),
                new AntibiogrammeVue.SensibiliteVue(ligne.getString("antimicrobien_code"), ligne.getString("interpretation"),
                        Optional.ofNullable(ligne.getString("valeur")), Optional.ofNullable(ligne.getString("unite")),
                        Optional.ofNullable(ligne.getString("methode"))));
    }

    public static LigneVersion version(ResultSet ligne) throws SQLException {
        return new LigneVersion(ligne.getObject("antibiogramme_id", UUID.class), ligne.getInt("numero"), ligne.getString("statut"),
                ligne.getObject("organisme_id", UUID.class), ligne.getObject("type_specimen_id", UUID.class),
                Optional.ofNullable(ligne.getObject("sejour_id", UUID.class)), ligne.getTimestamp("preleve_le").toLocalDateTime(),
                ligne.getTimestamp("recu_le").toInstant());
    }
}
