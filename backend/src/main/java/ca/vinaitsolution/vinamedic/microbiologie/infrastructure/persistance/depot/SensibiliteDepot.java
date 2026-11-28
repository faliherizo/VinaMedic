package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.SensibiliteJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Lignes d'un antibiogramme, en lecture seule (ajout seul, ADR 0043). */
public interface SensibiliteDepot extends Repository<SensibiliteJpa, SensibiliteJpa.Cle> {

    List<SensibiliteJpa> findByLocataireIdAndAntibiogrammeIdOrderByNumeroVersionAscRangAsc(UUID locataireId, UUID antibiogrammeId);
}
