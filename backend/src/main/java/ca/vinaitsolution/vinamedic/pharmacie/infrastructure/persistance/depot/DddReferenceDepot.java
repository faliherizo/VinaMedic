package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.DddReferenceJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Historique des DDD d'un antimicrobien, dans l'ordre des voies puis des dates d'effet. */
public interface DddReferenceDepot extends JpaRepository<DddReferenceJpa, DddReferenceJpa.Cle> {

    List<DddReferenceJpa> findByLocataireIdAndAntimicrobienIdOrderByVoieAscEffetDuAsc(UUID locataireId, UUID antimicrobienId);
}
