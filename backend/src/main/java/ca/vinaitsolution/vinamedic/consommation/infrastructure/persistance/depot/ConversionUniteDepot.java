package ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.consommation.infrastructure.persistance.jpa.ConversionUniteJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Spring Data (ADR 0009), lectures filtrées par tenant, aucune suppression ni mise à jour exposée (ajout seul). */
public interface ConversionUniteDepot extends Repository<ConversionUniteJpa, ConversionUniteJpa.Cle> {

    boolean existsByLocataireIdAndUniteSourceAndUniteCible(UUID locataireId, String uniteSource, String uniteCible);

    /** Une de plus que la borne du référentiel ({@code ConversionUniteLecture.MAXIMUM}), pour détecter un dépassement. */
    List<ConversionUniteJpa> findTop201ByLocataireIdOrderByUniteSourceAscUniteCibleAsc(UUID locataireId);

    long countByLocataireId(UUID locataireId);

    Page<ConversionUniteJpa> findByLocataireIdOrderByUniteSourceAscUniteCibleAsc(UUID locataireId, Pageable pagination);
}
