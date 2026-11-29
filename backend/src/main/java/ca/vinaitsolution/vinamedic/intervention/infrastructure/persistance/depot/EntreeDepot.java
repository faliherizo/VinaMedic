package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.EntreeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Entrées de l'historique, en lecture (ajout seul, ADR 0052 : aucune suppression ni mise à jour exposée) ; au plus 100. */
public interface EntreeDepot extends Repository<EntreeJpa, EntreeJpa.Cle> {

    List<EntreeJpa> findByLocataireIdAndInterventionIdOrderByRangAsc(UUID locataireId, UUID interventionId);
}
