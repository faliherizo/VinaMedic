package ca.vinaitsolution.vinamedic.decision.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;

import java.util.Optional;

/**
 * Cas chirurgicaux du tenant (VM-11). Les faits saisis ne se réécrivent jamais ; l'annulation est une écriture conditionnelle à
 * la version lue (ADR 0040) : dépassée, elle est refusée par {@code ModificationConcurrente}, rien n'est écrit.
 */
public interface ChirurgieRepository {

    void ajouter(Chirurgie chirurgie);

    /** Enregistre l'annulation du cas, sur sa version chargée. */
    void annuler(Chirurgie chirurgie);

    Optional<Chirurgie> parId(LocataireId locataire, ChirurgieId id);
}
