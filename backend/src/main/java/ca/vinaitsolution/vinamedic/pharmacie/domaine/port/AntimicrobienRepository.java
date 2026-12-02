package ca.vinaitsolution.vinamedic.pharmacie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;

import java.util.Optional;

/**
 * Antimicrobiens du tenant ; un antimicrobien d'un autre tenant n'existe pas. L'historique s'écrit en ajout seul (ADR 0041). Chaque
 * écriture enregistre la révision de l'agrégat à condition que la version en base soit encore {@code versionLue} ; sinon
 * {@link ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente} nommant l'auteur de la version courante
 * (ADR 0040), et rien n'est écrit.
 */
public interface AntimicrobienRepository {

    /** Enregistre l'antimicrobien et son historique ; refusé si le code est pris (CodeAntimicrobienDejaUtilise). */
    void ajouter(Antimicrobien antimicrobien);

    /** Remplace la description (libellés, abréviation, code ATC). */
    void decrire(Antimicrobien antimicrobien, VersionAgregat versionLue);

    /** Ajoute une DDD à l'historique ; refusé si la voie a déjà une DDD à cette date (DddDejaDefinie). */
    void ajouterDdd(Antimicrobien antimicrobien, VersionAgregat versionLue, DddReference ddd);

    /** Ajoute une période en cours ; refusé si une période est déjà en cours (DejaSousSurveillance). */
    void ouvrirSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance ouverte);

    /** Clôt la période en cours à la fin de {@code close} ; refusé si aucune n'est en cours (HorsSurveillance). */
    void cloreSurveillance(Antimicrobien antimicrobien, VersionAgregat versionLue, PeriodeSurveillance close);

    /**
     * Inscrit la reprise au journal des reprises puis répare l'historique dans la même transaction (ADR 0057) : retire la DDD
     * annulée, réécrit la DDD corrigée ou rouvre la période dont le retrait est annulé.
     */
    void reprendre(Antimicrobien antimicrobien, VersionAgregat versionLue, Reprise reprise);

    Optional<Antimicrobien> parId(LocataireId locataire, AntimicrobienId id);

    Optional<Antimicrobien> parCode(LocataireId locataire, CodeAntimicrobien code);
}
