package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.DefiSecondFacteur;

import java.util.Optional;

/** Défis du second facteur en cours, par empreinte (ADR 0045). */
public interface DefiSecondFacteurRepository {

    /** Ajoute le défi, ou remplace celui de même empreinte (nombre d'essais). */
    void enregistrer(DefiSecondFacteur defi);

    /** Défi relu verrouillé : deux codes concurrents ne dépassent jamais le nombre d'essais. */
    Optional<DefiSecondFacteur> chargerPourModification(LocataireId locataire, String empreinte);

    /** Consomme le défi (une seule session par défi). */
    void supprimer(LocataireId locataire, String empreinte);
}
