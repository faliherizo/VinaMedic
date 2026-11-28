package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.BrouillonEnCours;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.CodeRegleDejaUtilise;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VersionNonBrouillon;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot.RegleDepot;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot.VersionRegleDepot;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.RegleJpa;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.VersionRegleJpa;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionPersistanceMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionEcritureSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Règles en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. Versions en ajout seul (ADR 0041) ; chaque écriture
 * d'une règle existante fait d'abord avancer sa révision par une mise à jour conditionnelle sur la version lue, qui verrouille
 * la ligne jusqu'à la fin de la transaction (ADR 0040) : 0 ligne ⇒ la révision courante est relue et nomme son auteur.
 */
@Repository
public class RegleRepositoryAdaptateur implements RegleRepository {

    private final RegleDepot regles;
    private final VersionRegleDepot versions;
    private final DecisionPersistanceMappeur mappeur;
    private final PorteeLocataire portee;

    @PersistenceContext
    private EntityManager entites;

    public RegleRepositoryAdaptateur(RegleDepot regles, VersionRegleDepot versions, DecisionPersistanceMappeur mappeur,
                                     PorteeLocataire portee) {
        this.regles = regles;
        this.versions = versions;
        this.mappeur = mappeur;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(RegleDepistage regle) {
        portee.appliquer(regle.locataire());
        ecrire(() -> {
            entites.persist(mappeur.regle(regle));
            regle.versions().forEach(version -> entites.persist(mappeur.version(regle, version)));
        }, CodeRegleDejaUtilise::new);
    }

    @Override
    @Transactional
    public void ajouterVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle brouillon) {
        reviser(regle, versionLue);
        ecrire(() -> entites.persist(mappeur.version(regle, brouillon)), BrouillonEnCours::new);
    }

    @Override
    @Transactional
    public void deciderVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle decidee) {
        reviser(regle, versionLue);
        Signature decision = decidee.decision().orElseThrow();
        int decidees = entites.createNativeQuery(DecisionEcritureSql.DECISION_VERSION).setParameter("statut", decidee.statut().name())
                .setParameter("par", decision.par().sujet()).setParameter("le", decision.le())
                .setParameter("motif", decidee.motifRefus().orElse(null)).setParameter("locataire", regle.locataire().valeur())
                .setParameter("regle", regle.id().valeur()).setParameter("numero", decidee.numero()).executeUpdate();
        if (decidees == 0) {
            throw new VersionNonBrouillon();
        }
        entites.clear();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RegleDepistage> parId(LocataireId locataire, RegleId id) {
        portee.appliquer(locataire);
        return regles.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ligne -> mappeur.regle(ligne,
                versions.findByLocataireIdAndRegleIdOrderByNumeroAsc(locataire.valeur(), id.valeur())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegleDepistage> toutes(LocataireId locataire) {
        portee.appliquer(locataire);
        List<RegleJpa> lignes = regles.findByLocataireIdOrderByCodeAsc(locataire.valeur(), Limit.of(REGLES_MAXIMUM));
        if (lignes.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<VersionRegleJpa>> parRegle = versions.findByLocataireIdAndRegleIdInOrderByRegleIdAscNumeroAsc(
                locataire.valeur(), lignes.stream().map(ligne -> ligne.ligne().id()).toList()).stream()
                .collect(Collectors.groupingBy(version -> version.ligne().regleId()));
        return lignes.stream().map(ligne -> mappeur.regle(ligne, parRegle.getOrDefault(ligne.ligne().id(), List.of()))).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long nombre(LocataireId locataire) {
        portee.appliquer(locataire);
        return regles.countByLocataireId(locataire.valeur());
    }

    private void reviser(RegleDepistage regle, VersionAgregat versionLue) {
        portee.appliquer(regle.locataire());
        Revision revision = regle.revision();
        int modifiees = entites.createNativeQuery(DecisionEcritureSql.REVISION_REGLE)
                .setParameter("version", revision.version().numero())
                .setParameter("auteur", revision.auteur().map(Acteur::sujet).orElse(null)).setParameter("le", revision.le())
                .setParameter("locataire", regle.locataire().valeur()).setParameter("id", regle.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (modifiees == 0) {
            throw revisionCourante(regle).<RuntimeException>map(Revision::concurrente).orElseGet(RegleIntrouvable::new);
        }
    }

    private Optional<Revision> revisionCourante(RegleDepistage regle) {
        return entites.createNativeQuery(DecisionEcritureSql.REVISION_COURANTE_REGLE)
                .setParameter("locataire", regle.locataire().valeur()).setParameter("id", regle.id().valeur())
                .getResultStream().findFirst().map(ligne -> DecisionPersistanceMappeur.revision((Object[]) ligne));
    }

    /** Exécute puis écrit en base ; une violation d'unicité devient l'exception métier du doublon. */
    private void ecrire(Runnable ecriture, Supplier<? extends RuntimeException> doublon) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.estEnCause(erreur) ? doublon.get() : erreur;
        }
    }
}
