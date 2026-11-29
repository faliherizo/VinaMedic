package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot.ChirurgieDepot;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.ProphylaxiePersistanceMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.ProphylaxieSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.Optional;

/**
 * Cas chirurgicaux en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. L'annulation est une écriture
 * conditionnelle sur la version chargée (ADR 0040) ; dépassée, elle nomme l'auteur de la version courante.
 */
@Repository
public class ChirurgieRepositoryAdaptateur implements ChirurgieRepository {

    private final ChirurgieDepot chirurgies;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    @PersistenceContext
    private EntityManager entites;

    public ChirurgieRepositoryAdaptateur(ChirurgieDepot chirurgies, PorteeLocataire portee, JdbcClient jdbc) {
        this.chirurgies = chirurgies;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void ajouter(Chirurgie chirurgie) {
        portee.appliquer(chirurgie.locataire());
        entites.persist(ProphylaxiePersistanceMappeur.ligne(chirurgie));
        entites.flush();
    }

    @Override
    @Transactional
    public void annuler(Chirurgie chirurgie) {
        portee.appliquer(chirurgie.locataire());
        Chirurgie.Annulation annulation = chirurgie.annulation().orElseThrow(() -> new IllegalStateException("Cas non annulé"));
        Revision revision = chirurgie.revision();
        int modifiees = jdbc.sql(ProphylaxieSql.ANNULATION).param("le", Timestamp.from(annulation.signature().le()))
                .param("auteur", annulation.signature().par().sujet()).param("motif", annulation.motif())
                .param("version", revision.version().numero()).param("locataire", chirurgie.locataire().valeur())
                .param("id", chirurgie.id().valeur()).param("versionLue", chirurgie.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw jdbc.sql(ProphylaxieSql.REVISION_COURANTE).param("locataire", chirurgie.locataire().valeur())
                    .param("id", chirurgie.id().valeur()).query((ligne, rang) -> ProphylaxiePersistanceMappeur.revision(
                            ligne.getLong(1), ligne.getString(2), ligne.getLong(3))).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(ChirurgieIntrouvable::new);
        }
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Chirurgie> parId(LocataireId locataire, ChirurgieId id) {
        portee.appliquer(locataire);
        return chirurgies.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ProphylaxiePersistanceMappeur::chirurgie);
    }
}
