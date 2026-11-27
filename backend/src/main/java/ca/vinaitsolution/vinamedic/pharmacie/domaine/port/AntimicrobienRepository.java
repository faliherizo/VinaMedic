package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;

import java.util.Optional;

/**
 * Antimicrobiens du tenant ; un antimicrobien d'un autre tenant n'existe pas. L'historique s'écrit en ajout seul (ADR 0041) :
 * chaque écriture vise la version lue de l'agrégat et la fait avancer.
 *
 * @see ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienModifieEntreTemps version dépassée
 */
public interface AntimicrobienRepository {

    /** Enregistre l'antimicrobien et son historique ; refusé si le code est pris (CodeAntimicrobienDejaUtilise). */
    void ajouter(Antimicrobien antimicrobien);

    /** Remplace la description (libellés, abréviation, code ATC). */
    void decrire(Antimicrobien antimicrobien);

    /** Ajoute une DDD à l'historique ; refusé si la voie a déjà une DDD à cette date (DddDejaDefinie). */
    void ajouterDdd(Antimicrobien antimicrobien, DddReference ddd);

    /** Ajoute une période en cours ; refusé si une période est déjà en cours (DejaSousSurveillance). */
    void ouvrirSurveillance(Antimicrobien antimicrobien, PeriodeSurveillance ouverte);

    /** Clôt la période en cours à la fin de {@code close} ; refusé si aucune n'est en cours (HorsSurveillance). */
    void cloreSurveillance(Antimicrobien antimicrobien, PeriodeSurveillance close);

    Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id);

    Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code);
}
