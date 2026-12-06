package ca.vinaitsolution.vinamedic.support;

import org.springframework.jdbc.core.simple.JdbcClient;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Données d'essai des filtres par unité (VM-26) écrites par le propriétaire de la base : installations, unités et séjours en cours
 * d'un tenant, dont un lot massif pour éprouver la borne des usagers en séjour.
 */
public record StructureEtSejoursEssai(JdbcClient proprietaire, UUID locataire) {

    public void installation(UUID id, String nom) {
        proprietaire.sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du) VALUES (?, ?, ?, ?, ?)")
                .params(locataire, id, "I-" + id.toString().substring(0, 6), nom, LocalDate.parse("2020-01-01")).update();
    }

    public void unite(UUID id, UUID installation, String nom) {
        proprietaire.sql("INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom) VALUES (?, ?, ?, ?, ?)")
                .params(locataire, id, installation, "U-" + id.toString().substring(0, 6), nom).update();
    }

    /** Usager admis dans cette unité de cette installation, séjour en cours. */
    public void admettre(UUID patient, UUID installation, UUID unite) {
        peupler(installation, unite, patient, 1);
    }

    /** Sortie effective du séjour en cours de cet usager (VM-27 : un usager sorti n'a plus de lieu). */
    public void sortir(UUID patient) {
        proprietaire.sql("UPDATE parcours.sejour SET sorti_le = TIMESTAMP '2026-11-05 10:00' WHERE locataire_id = ? AND patient_id = ?")
                .params(locataire, patient).update();
    }

    /** {@code nombre} usagers distincts admis dans cette unité (le premier est {@code premier}, les autres aléatoires). */
    public void peupler(UUID installation, UUID unite, UUID premier, int nombre) {
        String lot = UUID.randomUUID().toString().substring(0, 8);
        proprietaire.sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le) "
                        + "SELECT ?, gen_random_uuid(), CASE WHEN g = 1 THEN ? ELSE gen_random_uuid() END, ?, ? || '-' || g, "
                        + "TIMESTAMP '2026-11-01 09:00' FROM generate_series(1, ?) g")
                .params(locataire, premier, installation, lot, nombre).update();
        proprietaire.sql("INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature) "
                        + "SELECT locataire_id, id, 0, ?, admis_le, 'ADMISSION' FROM parcours.sejour "
                        + "WHERE locataire_id = ? AND numero_visite LIKE ? || '-%'")
                .params(unite, locataire, lot).update();
    }
}
