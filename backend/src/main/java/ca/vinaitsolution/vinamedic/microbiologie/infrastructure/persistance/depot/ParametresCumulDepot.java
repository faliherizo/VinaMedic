package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.microbiologie.infrastructure.persistance.jpa.ParametresCumulJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Versions des paramètres de l'antibiogramme cumulé, en lecture seule (ajout seul : aucune suppression ni mise à jour exposée). */
public interface ParametresCumulDepot extends Repository<ParametresCumulJpa, ParametresCumulJpa.Cle> {

    Optional<ParametresCumulJpa> findFirstByLocataireIdOrderByNumeroDesc(UUID locataireId);
}
