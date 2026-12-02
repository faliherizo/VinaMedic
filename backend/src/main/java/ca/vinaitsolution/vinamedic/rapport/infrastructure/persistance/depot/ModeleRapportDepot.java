package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.jpa.ModeleRapportJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Modèles de rapport, en lecture ; l'insertion passe par le contexte de persistance, la modification par {@code ModeleRapportSql}. */
public interface ModeleRapportDepot extends Repository<ModeleRapportJpa, ModeleRapportJpa.Cle> {

    Optional<ModeleRapportJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<ModeleRapportJpa> findByLocataireIdOrderByCodeAsc(UUID locataireId, Limit limite);
}
