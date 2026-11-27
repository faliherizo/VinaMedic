package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.PeriodeSurveillanceJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Périodes de surveillance d'un antimicrobien (ajout seul, ADR 0041) : aucune suppression exposée ; la seule mise à jour admise pose
 * la fin de la période en cours.
 */
public interface PeriodeSurveillanceDepot extends Repository<PeriodeSurveillanceJpa, PeriodeSurveillanceJpa.Cle> {

    List<PeriodeSurveillanceJpa> findByLocataireIdAndAntimicrobienIdOrderByDebutAsc(UUID locataireId, UUID antimicrobienId);

    /** Nombre de périodes closes : 0 si aucune n'était en cours (index unique partiel : au plus une). */
    @Modifying
    @Query(value = "UPDATE pharmacie.periode_surveillance SET fin = :fin WHERE locataire_id = :locataire "
            + "AND antimicrobien_id = :antimicrobien AND fin IS NULL", nativeQuery = true)
    int cloreEnCours(@Param("locataire") UUID locataire, @Param("antimicrobien") UUID antimicrobien,
                     @Param("fin") LocalDate fin);
}
