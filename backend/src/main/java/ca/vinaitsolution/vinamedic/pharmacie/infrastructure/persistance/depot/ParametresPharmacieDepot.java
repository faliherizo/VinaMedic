package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.ParametresPharmacieJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Clé = tenant : ne lit que la ligne du tenant demandé ; la RLS reste le second rideau. Aucune suppression exposée. */
public interface ParametresPharmacieDepot extends Repository<ParametresPharmacieJpa, UUID> {

    Optional<ParametresPharmacieJpa> findByLocataireId(UUID locataireId);

    /** Crée la ligne vide (version 0) du tenant si elle manque : deux premières désignations concurrentes n'en insèrent qu'une. */
    @Modifying
    @Query(value = "INSERT INTO pharmacie.parametres (locataire_id) VALUES (:locataire) ON CONFLICT (locataire_id) DO NOTHING",
            nativeQuery = true)
    void initialiser(@Param("locataire") UUID locataire);
}
