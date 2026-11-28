package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Historique des administrations, en lecture seule (ajout seul, ADR 0042 : aucune suppression ni mise à jour exposée). */
public interface AdministrationDepot extends Repository<AdministrationJpa, AdministrationJpa.Cle> {

    /** Ligne en vigueur d'une administration chez la source : un ajout ou un remplacement qu'aucune ligne ne clôt. */
    @Query("SELECT a FROM AdministrationJpa a WHERE a.locataireId = :locataire AND a.systemeSource = :systeme "
            + "AND a.identifiantSource = :identifiant AND a.action <> 'ANNULATION' AND NOT EXISTS (SELECT 1 FROM AdministrationJpa c "
            + "WHERE c.locataireId = a.locataireId AND c.clotureId = a.id)")
    Optional<AdministrationJpa> enVigueur(@Param("locataire") UUID locataire, @Param("systeme") String systeme,
                                          @Param("identifiant") String identifiant);
}
