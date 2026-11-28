package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.AlerteJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

/** Alertes, lectures filtrées par tenant seulement (aucune suppression exposée) ; les écritures d'état passent par l'adaptateur. */
public interface AlerteDepot extends Repository<AlerteJpa, UUID> {

    Optional<AlerteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Optional<AlerteJpa> findByLocataireIdAndPatientIdAndRegleIdAndEtatIn(UUID locataireId, UUID patientId, UUID regleId,
                                                                         Collection<String> etats);
}
