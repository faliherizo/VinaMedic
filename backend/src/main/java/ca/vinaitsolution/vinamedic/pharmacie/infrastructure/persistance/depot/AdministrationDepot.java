package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AdministrationJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Historique des administrations, en lecture seule (ajout seul, ADR 0042 : aucune suppression ni mise à jour exposée). */
public interface AdministrationDepot extends Repository<AdministrationJpa, AdministrationJpa.Cle> {

    /**
     * Lignes en vigueur d'une administration chez la source : ajouts ou remplacements qu'aucune ligne ne clôt. Une au plus par
     * construction ; une liste pour signaler un historique incohérent plutôt qu'échouer.
     */
    @Query("SELECT a FROM AdministrationJpa a WHERE a.locataireId = :locataire AND a.connecteur = :connecteur "
            + "AND a.identifiantSource = :identifiant AND a.action <> 'ANNULATION' AND NOT EXISTS (SELECT 1 FROM AdministrationJpa c "
            + "WHERE c.locataireId = a.locataireId AND c.clotureId = a.id)")
    List<AdministrationJpa> enVigueur(@Param("locataire") UUID locataire, @Param("connecteur") String connecteur,
                                      @Param("identifiant") String identifiant);

    boolean existsByLocataireIdAndConnecteurAndIdentifiantSourceAndAction(UUID locataireId, String connecteur,
                                                                          String identifiantSource, String action);
}
