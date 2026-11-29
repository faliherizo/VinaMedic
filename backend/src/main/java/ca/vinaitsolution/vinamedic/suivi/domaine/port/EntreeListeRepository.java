package ca.vinaitsolution.vinamedic.suivi.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

import java.util.List;
import java.util.Optional;

/** Entrées des listes (ajouts, retraits, annotations) ; une par liste × usager, versionnée (ADR 0040). */
public interface EntreeListeRepository {

    /**
     * Ajoute l'entrée sous verrou de sa liste : le comptage et l'insertion se suivent pour deux ajouts simultanés.
     *
     * @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.UsagerDejaInscrit si l'usager a déjà une entrée dans la liste
     * @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListePleine       si la liste compte déjà
     *                                                                            {@value EntreeListe#MAXIMUM_PAR_LISTE} entrées
     */
    void ajouter(EntreeListe entree);

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si une autre écriture a pris la version */
    void enregistrer(EntreeListe entree, VersionAgregat versionLue);

    Optional<EntreeListe> parCle(EntreeListe.Cle cle);

    /** Entrées de la liste, par ordre de création ; au plus {@link EntreeListe#MAXIMUM_PAR_LISTE}. */
    List<EntreeListe> deLaListe(LocataireId locataire, ListeTravailId liste);

    long nombre(LocataireId locataire, ListeTravailId liste);
}
