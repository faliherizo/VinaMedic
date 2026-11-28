package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.AntibiogrammeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : lecture seule, toujours filtrée par tenant ; ajout par l'adaptateur, jamais de suppression. */
public interface AntibiogrammeDepot extends Repository<AntibiogrammeJpa, AntibiogrammeJpa.Cle> {

    Optional<AntibiogrammeJpa> findByLocataireIdAndResultatIdAndNumeroIsolat(UUID locataireId, UUID resultatId, String numeroIsolat);

    List<AntibiogrammeJpa> findByLocataireIdAndSystemeSourceAndIdentifiantSourceOrderByNumeroIsolatAsc(UUID locataireId,
                                                                                                        String systemeSource,
                                                                                                        String identifiantSource);
}
