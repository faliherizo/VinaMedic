package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.LienReinitialisationJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface LienReinitialisationDepot extends JpaRepository<LienReinitialisationJpa, String> {

    Optional<LienReinitialisationJpa> findByLocataireIdAndEmpreinte(UUID locataireId, String empreinte);

    Optional<LienReinitialisationJpa> findByLocataireIdAndUtilisateurId(UUID locataireId, UUID utilisateurId);

    /** Une seule suppression réussit, même en concurrence : le nombre de lignes tranche (usage unique). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM LienReinitialisationJpa l WHERE l.locataireId = :locataire AND l.empreinte = :empreinte")
    int consommer(UUID locataire, String empreinte);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM LienReinitialisationJpa l WHERE l.locataireId = :locataire AND l.utilisateurId = :utilisateur")
    void retirerDuCompte(UUID locataire, UUID utilisateur);
}
