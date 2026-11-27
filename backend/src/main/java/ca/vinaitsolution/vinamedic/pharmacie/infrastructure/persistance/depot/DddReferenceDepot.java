package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.DddReferenceJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Historique des DDD d'un antimicrobien, en lecture seule (ajout seul, ADR 0041 : aucune suppression ni mise à jour exposée). */
public interface DddReferenceDepot extends Repository<DddReferenceJpa, DddReferenceJpa.Cle> {

    List<DddReferenceJpa> findByLocataireIdAndAntimicrobienIdOrderByVoieAscEffetDuAsc(UUID locataireId, UUID antimicrobienId);
}
