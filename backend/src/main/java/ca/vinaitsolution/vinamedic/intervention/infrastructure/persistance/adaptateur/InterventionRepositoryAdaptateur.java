package ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.AlerteDejaTraitee;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.InterventionIntrouvable;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.InterventionRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.EntreeDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.depot.InterventionDepot;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.jpa.InterventionJpa;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.mappeur.InterventionPersistanceMappeur;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.persistance.sql.InterventionSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.Optional;

/**
 * Interventions en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. Entrées en ajout seul (ADR 0052) ; écrire une
 * intervention existante, c'est d'abord réécrire sa projection et sa révision sur la version chargée (ADR 0040), ce qui verrouille
 * la ligne jusqu'à la fin de la transaction — 0 ligne ⇒ la révision courante nomme son auteur —, puis insérer ses entrées nouvelles.
 */
@Repository
public class InterventionRepositoryAdaptateur implements InterventionRepository {

    private final InterventionDepot interventions;
    private final EntreeDepot entrees;
    private final InterventionPersistanceMappeur mappeur;
    private final Outils outils;

    @PersistenceContext
    private EntityManager entites;

    /** Portée du tenant et accès SQL de l'écriture conditionnelle. */
    public record Outils(PorteeLocataire portee, JdbcClient jdbc) {
    }

    public InterventionRepositoryAdaptateur(InterventionDepot interventions, EntreeDepot entrees, InterventionPersistanceMappeur mappeur,
                                            Outils outils) {
        this.interventions = interventions;
        this.entrees = entrees;
        this.mappeur = mappeur;
        this.outils = outils;
    }

    @Override
    @Transactional
    public void ajouter(Intervention intervention) {
        outils.portee().appliquer(intervention.locataire());
        try {
            entites.persist(mappeur.intervention(intervention));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, AlerteDejaTraitee::new);
        }
        ajouterEntrees(intervention);
    }

    @Override
    @Transactional
    public void enregistrer(Intervention intervention) {
        outils.portee().appliquer(intervention.locataire());
        InterventionJpa.Etat etat = mappeur.etat(intervention);
        Revision revision = intervention.revision();
        int modifiees = outils.jdbc().sql(InterventionSql.PROJECTION).param("type", etat.typeCode())
                .param("resultat", etat.resultatCode(), Types.VARCHAR).param("recommandation", etat.recommandation())
                .param("dernierSuivi", etat.dernierSuiviDu(), Types.DATE).param("entrees", etat.entrees())
                .param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", intervention.locataire().valeur())
                .param("id", intervention.id().valeur()).param("versionLue", intervention.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw revisionCourante(intervention).<RuntimeException>map(Revision::concurrente).orElseGet(InterventionIntrouvable::new);
        }
        ajouterEntrees(intervention);
    }

    private Optional<Revision> revisionCourante(Intervention intervention) {
        return outils.jdbc().sql(InterventionSql.REVISION_COURANTE).param("locataire", intervention.locataire().valeur())
                .param("id", intervention.id().valeur())
                .query((ligne, rang) -> InterventionPersistanceMappeur.revision(ligne.getLong(1), ligne.getString(2),
                        Instant.ofEpochMilli(ligne.getLong(3)))).optional();
    }

    private void ajouterEntrees(Intervention intervention) {
        intervention.entreesNouvelles().forEach(entree -> entites.persist(mappeur.entree(intervention, entree)));
        entites.flush();
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Intervention> parId(LocataireId locataire, InterventionId id) {
        outils.portee().appliquer(locataire);
        return interventions.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ligne -> mappeur.intervention(ligne,
                entrees.findByLocataireIdAndInterventionIdOrderByRangAsc(locataire.valeur(), id.valeur())));
    }
}
