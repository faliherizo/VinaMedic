package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data (ADR 0009), interface minimale : lectures filtrées par tenant seulement (aucune suppression exposée) ; la RLS reste le
 * second rideau. Les écritures conditionnelles sont faites par l'adaptateur.
 */
public interface AntimicrobienDepot extends Repository<AntimicrobienJpa, UUID> {

    Optional<AntimicrobienJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<AntimicrobienJpa> findByLocataireIdAndCode(UUID locataireId, String code);
}
