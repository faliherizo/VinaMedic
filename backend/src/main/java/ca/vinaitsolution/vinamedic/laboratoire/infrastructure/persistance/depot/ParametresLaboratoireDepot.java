package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.depot;

import ca.vinaitsolution.vinamedic.laboratoire.infrastructure.persistance.jpa.ParametresLaboratoireJpa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;

import java.util.UUID;

/** Clé = tenant : {@code findById} ne lit que la ligne du tenant demandé ; la RLS reste le second rideau. */
public interface ParametresLaboratoireDepot extends JpaRepository<ParametresLaboratoireJpa, UUID> {

    /** Crée la ligne vide du tenant si elle manque : deux premières désignations concurrentes n'en insèrent qu'une. */
    @Modifying
    @Query(value = "INSERT INTO laboratoire.parametres (locataire_id) VALUES (:locataire) ON CONFLICT (locataire_id) DO NOTHING",
            nativeQuery = true)
    void initialiser(@Param("locataire") UUID locataire);
}
