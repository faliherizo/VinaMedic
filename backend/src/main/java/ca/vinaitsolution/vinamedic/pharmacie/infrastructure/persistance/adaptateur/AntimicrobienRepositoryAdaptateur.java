package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienModifieEntreTemps;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AntimicrobienDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.DddReferenceDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.PeriodeSurveillanceDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.DddReferenceJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.PeriodeSurveillanceJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import org.hibernate.StaleStateException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. Historique en ajout seul (ADR 0041) : chaque écriture fait
 * d'abord avancer la version lue de l'antimicrobien (mise à jour conditionnelle, qui verrouille la ligne) puis insère sa ligne ;
 * une version dépassée, ou une écriture concurrente validée avant, annule tout et répond 409.
 */
@Repository
public class AntimicrobienRepositoryAdaptateur implements AntimicrobienRepository {

    private final AntimicrobienDepot antimicrobiens;
    private final DddReferenceDepot ddd;
    private final PeriodeSurveillanceDepot periodes;
    private final PorteeLocataire portee;

    @PersistenceContext
    private EntityManager entites;

    public AntimicrobienRepositoryAdaptateur(AntimicrobienDepot antimicrobiens, DddReferenceDepot ddd,
                                             PeriodeSurveillanceDepot periodes, PorteeLocataire portee) {
        this.antimicrobiens = antimicrobiens;
        this.ddd = ddd;
        this.periodes = periodes;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Antimicrobien antimicrobien) {
        portee.appliquer(antimicrobien.locataire());
        UUID locataire = antimicrobien.locataire().valeur();
        UUID id = antimicrobien.id().valeur();
        ecrire(() -> {
            entites.persist(new AntimicrobienJpa(antimicrobien));
            antimicrobien.historique().ddd().forEach(reference -> entites.persist(new DddReferenceJpa(locataire, id, reference)));
            antimicrobien.historique().surveillances()
                    .forEach(periode -> entites.persist(new PeriodeSurveillanceJpa(locataire, id, periode)));
        }, CodeAntimicrobienDejaUtilise::new);
    }

    @Override
    @Transactional
    public void decrire(Antimicrobien antimicrobien) {
        verrouiller(antimicrobien);
        AntimicrobienJpa ligne = antimicrobiens.findByLocataireIdAndId(antimicrobien.locataire().valeur(),
                antimicrobien.id().valeur()).orElseThrow(AntimicrobienIntrouvable::new);
        entites.refresh(ligne);
        ecrire(() -> ligne.decrire(antimicrobien.description()), AntimicrobienModifieEntreTemps::new);
    }

    @Override
    @Transactional
    public void ajouterDdd(Antimicrobien antimicrobien, DddReference reference) {
        verrouiller(antimicrobien);
        ecrire(() -> entites.persist(new DddReferenceJpa(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(),
                reference)), DddDejaDefinie::new);
    }

    @Override
    @Transactional
    public void ouvrirSurveillance(Antimicrobien antimicrobien, PeriodeSurveillance ouverte) {
        verrouiller(antimicrobien);
        ecrire(() -> entites.persist(new PeriodeSurveillanceJpa(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(),
                ouverte)), DejaSousSurveillance::new);
    }

    @Override
    @Transactional
    public void cloreSurveillance(Antimicrobien antimicrobien, PeriodeSurveillance close) {
        verrouiller(antimicrobien);
        ecrire(() -> {
            int closes = periodes.cloreEnCours(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(),
                    close.fin().orElseThrow());
            if (closes == 0) {
                throw new HorsSurveillance();
            }
        }, HorsSurveillance::new);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id) {
        portee.appliquer(locataire);
        return antimicrobiens.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(this::reconstituer);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code) {
        portee.appliquer(locataire);
        return antimicrobiens.findByLocataireIdAndCode(locataire.valeur(), code.valeur()).map(this::reconstituer);
    }

    private Antimicrobien reconstituer(AntimicrobienJpa ligne) {
        return PharmaciePersistanceMappeur.antimicrobien(ligne,
                ddd.findByLocataireIdAndAntimicrobienIdOrderByVoieAscEffetDuAsc(ligne.locataireId(), ligne.id()),
                periodes.findByLocataireIdAndAntimicrobienIdOrderByDebutAsc(ligne.locataireId(), ligne.id()));
    }

    /**
     * Fait avancer la version lue par l'agrégat (verrou de la ligne jusqu'à la fin de la transaction) ; une version dépassée,
     * ou une écriture concurrente validée avant, répond 409 ; un antimicrobien absent, 404.
     */
    private void verrouiller(Antimicrobien antimicrobien) {
        portee.appliquer(antimicrobien.locataire());
        UUID locataire = antimicrobien.locataire().valeur();
        UUID id = antimicrobien.id().valeur();
        if (antimicrobiens.avancerVersion(locataire, id, antimicrobien.version()) == 0) {
            throw antimicrobiens.findByLocataireIdAndId(locataire, id).isPresent() ? new AntimicrobienModifieEntreTemps()
                    : new AntimicrobienIntrouvable();
        }
    }

    /** Exécute puis écrit en base ; une version dépassée devient 409, un doublon l'exception métier du doublon. */
    private void ecrire(Runnable ecriture, Supplier<? extends RuntimeException> doublon) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw estConcurrente(erreur) ? new AntimicrobienModifieEntreTemps() : ViolationUnicite.traduire(erreur, doublon);
        }
    }

    static boolean estConcurrente(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof OptimisticLockException || cause instanceof StaleStateException
                    || cause instanceof OptimisticLockingFailureException) {
                return true;
            }
        }
        return false;
    }
}
