package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.JournalAccesJpa;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Journal des accès : lecture seulement ici ; l'ajout passe par l'adaptateur (aucune modification ni suppression). La consultation
 * filtrée est une spécification composée par l'adaptateur de lecture (VM-21).
 */
public interface JournalAccesDepot extends Repository<JournalAccesJpa, UUID>, JpaSpecificationExecutor<JournalAccesJpa> {

    /** Tranche de la chaîne sur la clé du rang (VM-21) ; une entrée hors chaîne (rang nul) n'en fait pas partie. */
    List<JournalAccesJpa> findTop100ByLocataireIdAndRangGreaterThanAndRangLessThanEqualOrderByRangAsc(UUID locataireId, long apres, long jusqua);
}
