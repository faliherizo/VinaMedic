package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.VersionAntibiogrammeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Versions d'un antibiogramme, en lecture seule (ajout seul, ADR 0043 : aucune suppression ni mise à jour exposée). */
public interface VersionAntibiogrammeDepot extends Repository<VersionAntibiogrammeJpa, VersionAntibiogrammeJpa.Cle> {

    List<VersionAntibiogrammeJpa> findByLocataireIdAndAntibiogrammeIdOrderByNumeroAsc(UUID locataireId, UUID antibiogrammeId);
}
