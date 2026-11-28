package ca.vinaitsolution.vinamedic.microbiologie.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;

import java.util.List;
import java.util.Optional;

/**
 * Antibiogrammes du tenant, en ajout seul (ADR 0043) : on ajoute un antibiogramme ou sa version courante, jamais on ne modifie ni
 * ne supprime une version. Deux ajouts concurrents de la même version : {@code ReceptionConcurrente}.
 */
public interface AntibiogrammeRepository {

    Optional<Antibiogramme> parIsolat(LocataireId locataire, ResultatRef resultat, NumeroIsolat isolat);

    /** Antibiogrammes déjà reçus pour le résultat de cette origine (système source, OBR-3.1), par numéro d'isolat. */
    List<Antibiogramme> parOrigine(LocataireId locataire, OrigineAntibiogramme origine);

    /** Enregistre un antibiogramme nouveau et toutes ses versions. */
    void ajouter(Antibiogramme antibiogramme);

    /** Enregistre la version courante d'un antibiogramme déjà enregistré. */
    void ajouterVersion(Antibiogramme antibiogramme);
}
