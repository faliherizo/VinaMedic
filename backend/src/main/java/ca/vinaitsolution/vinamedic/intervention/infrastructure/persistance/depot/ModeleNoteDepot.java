package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.ModeleNoteJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Modèles de note, en lecture ; l'insertion passe par le contexte de persistance, la modification par {@code NotesSql}. */
public interface ModeleNoteDepot extends Repository<ModeleNoteJpa, ModeleNoteJpa.Cle> {

    Optional<ModeleNoteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<ModeleNoteJpa> findByLocataireIdOrderByCodeAsc(UUID locataireId, Limit limite);
}
