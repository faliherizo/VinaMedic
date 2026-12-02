package ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.CodeAntimicrobienDejaUtilise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DddDejaDefinie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.DejaSousSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.HorsSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.AntimicrobienDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.DddReferenceDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.depot.PeriodeSurveillanceDepot;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.AntimicrobienJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.DddReferenceJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.jpa.PeriodeSurveillanceJpa;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.mappeur.PharmaciePersistanceMappeur;
import ca.vinaitsolution.vinamedic.pharmacie.infrastructure.persistance.sql.PharmacieEcritureSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.hibernate.query.NativeQuery;
import org.hibernate.type.StandardBasicTypes;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. Historique en ajout seul (ADR 0041). Verrou optimiste commun
 * (ADR 0040) : chaque écriture enregistre la révision de l'agrégat par une mise à jour conditionnelle sur la version lue, qui
 * verrouille la ligne jusqu'à la fin de la transaction ; 0 ligne ⇒ la révision courante est relue et
 * {@link ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente} nomme son auteur, rien n'est écrit.
 */
@Repository
public class AntimicrobienRepositoryAdaptateur implements AntimicrobienRepository {

    /** SQLSTATE d'une contrainte d'exclusion : période de surveillance qui en chevaucherait une autre. */
    static final String CHEVAUCHEMENT = "23P01";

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
    public void decrire(Antimicrobien antimicrobien, VersionAgregat versionLue) {
        Antimicrobien.Description description = antimicrobien.description();
        reviser(antimicrobien, versionLue, entites.createNativeQuery(PharmacieEcritureSql.DESCRIPTION)
                .setParameter("libelleFr", description.libelles().francais())
                .setParameter("libelleEn", description.libelles().anglais().orElse(null))
                .setParameter("abreviation", description.abreviation().valeur())
                .setParameter("codeAtc", description.codeAtc().valeur()));
    }

    @Override
    @Transactional
    public void ajouterDdd(Antimicrobien antimicrobien, VersionAgregat versionLue, DddReference reference) {
        reviser(antimicrobien, versionLue, entites.createNativeQuery(PharmacieEcritureSql.REVISION));
        ecrire(() -> entites.persist(new DddReferenceJpa(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(),
                reference)), DddDejaDefinie::new);
    }

    @Override
    @Transactional
    public void ouvrirSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance ouverte) {
        reviser(antimicrobien, versionLue, entites.createNativeQuery(PharmacieEcritureSql.REVISION));
        ecrire(() -> entites.persist(new PeriodeSurveillanceJpa(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(),
                ouverte)), DejaSousSurveillance::new);
    }

    @Override
    @Transactional
    public void cloreSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance close) {
        reviser(antimicrobien, versionLue, entites.createNativeQuery(PharmacieEcritureSql.REVISION));
        int closes = periodes.cloreEnCours(antimicrobien.locataire().valeur(), antimicrobien.id().valeur(), close.fin().orElseThrow());
        if (closes == 0) {
            throw new HorsSurveillance();
        }
    }

    /**
     * Révision sur la version lue, entrée du journal des reprises, puis réparation de la ligne reprise : le déclencheur de
     * l'historique ne l'accepte qu'en présence de l'entrée de la même transaction (ADR 0057).
     */
    @Override
    @Transactional
    public void reprendre(Antimicrobien antimicrobien, VersionAgregat versionLue, Reprise reprise) {
        reviser(antimicrobien, versionLue, entites.createNativeQuery(PharmacieEcritureSql.REVISION));
        Optional<DddReference> avant = reprise.changement().avant();
        Optional<DddReference> apres = reprise.changement().apres();
        NativeQuery<?> entree = cible(antimicrobien, reprise, entites.createNativeQuery(PharmacieEcritureSql.REPRISE))
                .unwrap(NativeQuery.class);
        entree.setParameter("nature", reprise.nature().name())
                .setParameter("quantiteAvant", avant.map(ddd -> ddd.quantite().valeur()).orElse(null), StandardBasicTypes.BIG_DECIMAL)
                .setParameter("uniteAvant", avant.map(ddd -> ddd.unite().code()).orElse(null), StandardBasicTypes.STRING)
                .setParameter("quantiteApres", apres.map(ddd -> ddd.quantite().valeur()).orElse(null), StandardBasicTypes.BIG_DECIMAL)
                .setParameter("uniteApres", apres.map(ddd -> ddd.unite().code()).orElse(null), StandardBasicTypes.STRING)
                .setParameter("finAvant", reprise.changement().finAvant().orElse(null), StandardBasicTypes.LOCAL_DATE)
                .setParameter("motif", reprise.trace().motif().valeur()).setParameter("auteur", reprise.trace().auteur().sujet())
                .setParameter("le", reprise.trace().le()).executeUpdate();
        if (reparation(antimicrobien, reprise).executeUpdate() != 1) {
            throw new IllegalStateException("Reprise sans ligne à réparer : " + reprise.nature());
        }
    }

    private Query reparation(Antimicrobien antimicrobien, Reprise reprise) {
        return switch (reprise.nature()) {
            case ANNULATION_DDD -> cible(antimicrobien, reprise, entites.createNativeQuery(PharmacieEcritureSql.ANNULATION_DDD));
            case CORRECTION_DDD -> {
                DddReference corrigee = reprise.changement().apres().orElseThrow();
                yield cible(antimicrobien, reprise, entites.createNativeQuery(PharmacieEcritureSql.CORRECTION_DDD))
                        .setParameter("quantite", corrigee.quantite().valeur()).setParameter("unite", corrigee.unite().code());
            }
            case ANNULATION_RETRAIT -> entites.createNativeQuery(PharmacieEcritureSql.ANNULATION_RETRAIT)
                    .setParameter("locataire", antimicrobien.locataire().valeur()).setParameter("id", antimicrobien.id().valeur())
                    .setParameter("date", reprise.echeance().date())
                    .setParameter("finAvant", reprise.changement().finAvant().orElseThrow());
        };
    }

    /** Tenant, antimicrobien, voie (absente pour une période : nulle typée) et date de la ligne reprise. */
    private static Query cible(Antimicrobien antimicrobien, Reprise reprise, Query requete) {
        requete.unwrap(NativeQuery.class).setParameter("voie", reprise.echeance().voie().map(VoieAdministration::code).orElse(null),
                StandardBasicTypes.STRING);
        return requete.setParameter("locataire", antimicrobien.locataire().valeur()).setParameter("id", antimicrobien.id().valeur())
                .setParameter("date", reprise.echeance().date());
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
     * Enregistre la révision de l'agrégat si la version en base est encore celle lue ; sinon relit la révision courante (READ
     * COMMITTED : celle de l'écriture validée avant) et refuse en nommant son auteur, ou 404 si l'antimicrobien n'existe pas.
     */
    private void reviser(Antimicrobien antimicrobien, VersionAgregat versionLue, Query ecriture) {
        portee.appliquer(antimicrobien.locataire());
        Revision revision = antimicrobien.revision();
        int modifiees = ecriture.setParameter("version", revision.version().numero())
                .setParameter("auteur", revision.auteur().map(Acteur::sujet).orElse(null))
                .setParameter("le", revision.le())
                .setParameter("locataire", antimicrobien.locataire().valeur()).setParameter("id", antimicrobien.id().valeur())
                .setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (modifiees == 0) {
            throw revisionCourante(antimicrobien).<RuntimeException>map(Revision::concurrente)
                    .orElseGet(AntimicrobienIntrouvable::new);
        }
    }

    private Optional<Revision> revisionCourante(Antimicrobien antimicrobien) {
        return entites.createNativeQuery(PharmacieEcritureSql.REVISION_COURANTE)
                .setParameter("locataire", antimicrobien.locataire().valeur()).setParameter("id", antimicrobien.id().valeur())
                .getResultStream().findFirst().map(ligne -> PharmaciePersistanceMappeur.revision((Object[]) ligne));
    }

    /** Exécute puis écrit en base ; un doublon ou un chevauchement devient l'exception métier du doublon. */
    private void ecrire(Runnable ecriture, Supplier<? extends RuntimeException> doublon) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.estEnCause(erreur) || estUnChevauchement(erreur) ? doublon.get() : erreur;
        }
    }

    private static boolean estUnChevauchement(Throwable erreur) {
        for (Throwable cause = erreur; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && CHEVAUCHEMENT.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
