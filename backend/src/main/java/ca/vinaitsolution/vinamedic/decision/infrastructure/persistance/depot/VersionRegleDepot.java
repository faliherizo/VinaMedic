package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.VersionRegleJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Versions des règles, en lecture (ajout seul, ADR 0041 : aucune suppression ni mise à jour exposée). */
public interface VersionRegleDepot extends Repository<VersionRegleJpa, VersionRegleJpa.Cle> {

    List<VersionRegleJpa> findByLocataireIdAndRegleIdOrderByNumeroAsc(UUID locataireId, UUID regleId);

    List<VersionRegleJpa> findByLocataireIdAndRegleIdInOrderByRegleIdAscNumeroAsc(UUID locataireId, Collection<UUID> regles);
}
