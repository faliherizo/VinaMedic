package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.SignatureNoteJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Signatures d'une note, en lecture (ajout seul) ; au plus une par version. */
public interface SignatureNoteDepot extends Repository<SignatureNoteJpa, SignatureNoteJpa.Cle> {

    List<SignatureNoteJpa> findByLocataireIdAndNoteIdOrderByVersionNoAsc(UUID locataireId, UUID noteId);
}
