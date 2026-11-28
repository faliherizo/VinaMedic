package ca.vinaitsolution.vinamedic.decision.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

import java.util.List;
import java.util.Optional;

/**
 * Règles de dépistage du tenant. Versions en ajout seul (ADR 0041) ; chaque écriture d'une règle existante est conditionnelle à
 * la version lue (ADR 0040) : dépassée, elle est refusée par {@code ModificationConcurrente}, rien n'est écrit.
 */
public interface RegleRepository {

    /** Au plus ce nombre de règles par tenant : chaque évaluation les lit toutes. */
    int REGLES_MAXIMUM = 200;

    /** @throws ca.vinaitsolution.vinamedic.decision.domaine.exception.CodeRegleDejaUtilise si le code est pris */
    void ajouter(RegleDepistage regle);

    void ajouterVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle brouillon);

    /** Enregistre la décision (approbation, refus) d'un brouillon. */
    void deciderVersion(RegleDepistage regle, VersionAgregat versionLue, VersionRegle decidee);

    Optional<RegleDepistage> parId(LocataireId locataire, RegleId id);

    /** Toutes les règles du tenant et leurs versions, au plus {@link #REGLES_MAXIMUM}. */
    List<RegleDepistage> toutes(LocataireId locataire);

    long nombre(LocataireId locataire);
}
