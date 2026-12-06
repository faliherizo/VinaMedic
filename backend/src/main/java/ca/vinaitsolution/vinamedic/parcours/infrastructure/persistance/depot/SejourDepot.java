package ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.SejourJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface SejourDepot extends JpaRepository<SejourJpa, UUID> {

    Optional<SejourJpa> findByLocataireIdAndInstallationIdAndNumeroVisite(UUID locataireId, UUID installationId,
                                                                          String numeroVisite);

    /** VM-20 : séjour non annulé de cette visite (port publié {@code RepertoireSejours}). */
    Optional<SejourJpa> findByLocataireIdAndInstallationIdAndNumeroVisiteAndAnnuleLeIsNull(UUID locataireId, UUID installationId,
                                                                                         String numeroVisite);

    /** VM-20 : séjour non annulé de cet identifiant (port publié {@code RepertoireSejours}). */
    Optional<SejourJpa> findByLocataireIdAndIdAndAnnuleLeIsNull(UUID locataireId, UUID id);

    List<SejourJpa> findFirst200ByLocataireIdAndPatientIdOrderByAdmisLeDesc(UUID locataireId, UUID patientId);

    /**
     * Séjours du patient qui chevauchent {@code [debut, fin[} (VM-08) : admis avant la fin, pas sortis avant le début ; filtrés en
     * SQL, puis bornés à 200 (aucun usager n'a 200 séjours sur une fenêtre de 92 jours).
     */
    @Query(value = "SELECT * FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.patient_id = :patient "
            + "AND s.admis_le < :fin AND (s.sorti_le IS NULL OR s.sorti_le >= :debut) ORDER BY s.admis_le, s.id LIMIT 200",
            nativeQuery = true)
    List<SejourJpa> chevauchant(@Param("locataire") UUID locataire, @Param("patient") UUID patient,
                                @Param("debut") LocalDateTime debut, @Param("fin") LocalDateTime fin);

    /** Séjour en cours à ce moment (ST-17) : admis au plus tard à ce moment, sorti après ou pas encore sorti ; le plus récent. */
    @Query(value = "SELECT * FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.annule_le IS NULL AND s.patient_id = :patient AND s.admis_le <= :moment "
            + "AND (s.sorti_le IS NULL OR s.sorti_le > :moment) ORDER BY s.admis_le DESC LIMIT 1", nativeQuery = true)
    Optional<SejourJpa> enCoursLe(@Param("locataire") UUID locataire, @Param("patient") UUID patient, @Param("moment") LocalDateTime moment);

    /** Patients-jours (ST-03 bis) : agrégat SQL, jour d'admission compté, jour de sortie non compté, {@code apres} exclu. */
    @Query(value = "SELECT COALESCE(SUM(GREATEST(0, LEAST(COALESCE(CAST(s.sorti_le AS date), :apres), :apres) "
            + "- GREATEST(CAST(s.admis_le AS date), :debut))), 0) FROM parcours.sejour s WHERE s.locataire_id = :locataire AND s.annule_le IS NULL "
            + "AND s.installation_id = :installation AND CAST(s.admis_le AS date) < :apres "
            + "AND (s.sorti_le IS NULL OR CAST(s.sorti_le AS date) > :debut)", nativeQuery = true)
    long patientsJours(@Param("locataire") UUID locataire, @Param("installation") UUID installation,
                       @Param("debut") LocalDate debut, @Param("apres") LocalDate apres);
}
