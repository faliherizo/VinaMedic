package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.AlerteIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.AlerteRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.depot.AlerteDepot;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.AlerteJpa;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur.DecisionPersistanceMappeur;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.sql.DecisionEcritureSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Alertes en Spring Data JPA / Hibernate (ADR 0009), dans la portée du tenant. La clé usager × règle est verrouillée par un
 * verrou consultatif de transaction avant toute lecture (ADR 0048) ; un changement d'état est une écriture conditionnelle sur la
 * version chargée (ADR 0040) suivie de l'ajout de ses transitions à l'historique. Le contexte de persistance est vidé après
 * chaque écriture native : une relecture dans la même transaction voit l'état écrit.
 */
@Repository
public class AlerteRepositoryAdaptateur implements AlerteRepository {

    private static final List<String> OUVERTES = Arrays.stream(EtatAlerte.values()).filter(EtatAlerte::estOuverte)
            .map(EtatAlerte::name).toList();

    private final AlerteDepot alertes;
    private final DecisionPersistanceMappeur mappeur;
    private final PorteeLocataire portee;
    private final JdbcClient jdbc;

    @PersistenceContext
    private EntityManager entites;

    public AlerteRepositoryAdaptateur(AlerteDepot alertes, DecisionPersistanceMappeur mappeur, PorteeLocataire portee,
                                      JdbcClient jdbc) {
        this.alertes = alertes;
        this.mappeur = mappeur;
        this.portee = portee;
        this.jdbc = jdbc;
    }

    /** Le verrou ne vaut que dans la transaction de l'appelant : il en exige une. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public SituationCle verrouiller(LocataireId locataire, PatientRef patient, RegleId regle) {
        portee.appliquer(locataire);
        jdbc.sql(DecisionEcritureSql.VERROU_CLE)
                .param("cle", DecisionPersistanceMappeur.cle(locataire.valeur(), patient.valeur(), regle.valeur()))
                .query().singleRow();
        entites.clear();
        Optional<Alerte> ouverte = alertes.findByLocataireIdAndPatientIdAndRegleIdAndEtatIn(locataire.valeur(), patient.valeur(),
                regle.valeur(), OUVERTES).map(this::reconstituer);
        Optional<LocalDate> cloture = jdbc.sql(DecisionEcritureSql.DERNIERE_CLOTURE).param("locataire", locataire.valeur())
                .param("patient", patient.valeur()).param("regle", regle.valeur()).query(LocalDate.class).optional();
        return new SituationCle(ouverte, cloture);
    }

    @Override
    @Transactional
    public void ajouter(Alerte alerte) {
        portee.appliquer(alerte.locataire());
        entites.persist(mappeur.alerte(alerte));
        ajouterTransitions(alerte);
    }

    /**
     * Le constat (colonnes du dépistage) et l'état (colonnes de l'action, sur la version lue) s'écrivent séparément : un constat
     * et une action simultanés ne s'effacent pas l'un l'autre.
     */
    @Override
    @Transactional
    public void enregistrer(Alerte alerte) {
        portee.appliquer(alerte.locataire());
        AlerteJpa.Ligne ligne = mappeur.alerte(alerte).ligne();
        entites.flush();
        if (alerte.estConstatee() && constater(ligne) == 0) {
            throw new AlerteIntrouvable();
        }
        if (alerte.estModifiee()) {
            changerEtat(alerte, ligne);
        }
        ajouterTransitions(alerte);
        entites.clear();
    }

    private int constater(AlerteJpa.Ligne ligne) {
        return jdbc.sql(DecisionEcritureSql.CONSTAT_ALERTE)
                .param("versionRegle", ligne.versionRegle()).param("strategie", ligne.strategie())
                .param("nature", ligne.nature()).param("prioriteCode", ligne.prioriteCode())
                .param("prioriteRang", ligne.prioriteRang()).param("motifCode", ligne.motifCode())
                .param("motifArguments", ligne.motifArguments()).param("suggestionFr", ligne.suggestionFr())
                .param("suggestionEn", ligne.suggestionEn(), Types.VARCHAR)
                .param("constateLe", Timestamp.from(ligne.constateLe())).param("locataire", ligne.locataireId())
                .param("id", ligne.id()).update();
    }

    private void changerEtat(Alerte alerte, AlerteJpa.Ligne ligne) {
        Revision revision = alerte.revision();
        int modifiees = jdbc.sql(DecisionEcritureSql.ETAT_ALERTE).param("etat", ligne.etat())
                .param("reporteeAu", ligne.reporteeAu(), Types.DATE).param("nouvelleDu", ligne.nouvelleDu())
                .param("closeDu", ligne.closeDu(), Types.DATE).param("version", revision.version().numero())
                .param("auteur", revision.auteur().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                .param("le", Timestamp.from(revision.le())).param("locataire", ligne.locataireId()).param("id", ligne.id())
                .param("versionLue", alerte.versionChargee().numero()).update();
        if (modifiees == 0) {
            throw jdbc.sql(DecisionEcritureSql.REVISION_COURANTE_ALERTE).param("locataire", ligne.locataireId())
                    .param("id", ligne.id()).query((resultat, rang) -> DecisionPersistanceMappeur.revision(new Object[] {
                            resultat.getLong(1), resultat.getString(2), resultat.getLong(3)})).optional()
                    .<RuntimeException>map(Revision::concurrente).orElseGet(AlerteIntrouvable::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Alerte> parId(LocataireId locataire, AlerteId id) {
        portee.appliquer(locataire);
        return alertes.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(this::reconstituer);
    }

    private Alerte reconstituer(AlerteJpa ligne) {
        int transitions = jdbc.sql(DecisionEcritureSql.NOMBRE_TRANSITIONS).param("locataire", ligne.ligne().locataireId())
                .param("id", ligne.ligne().id()).query(Integer.class).single();
        return mappeur.alerte(ligne, transitions);
    }

    /** Lignes ajoutées à l'historique (ajout seul), aux rangs qui suivent les lignes déjà enregistrées. */
    private void ajouterTransitions(Alerte alerte) {
        entites.flush();
        List<TransitionAlerte> transitions = alerte.transitionsNouvelles();
        for (int rang = 0; rang < transitions.size(); rang++) {
            TransitionAlerte transition = transitions.get(rang);
            jdbc.sql(DecisionEcritureSql.TRANSITION).param("locataire", alerte.locataire().valeur()).param("alerte", alerte.id().valeur())
                    .param("rang", alerte.transitionsEnregistrees() + rang + 1).param("etat", transition.etat().name())
                    .param("le", Timestamp.from(transition.le()))
                    .param("par", transition.par().map(Acteur::sujet).orElse(null), Types.VARCHAR)
                    .param("reporteeAu", transition.reporteeAu().orElse(null), Types.DATE)
                    .param("motif", transition.motif().orElse(null), Types.VARCHAR).update();
        }
    }
}
