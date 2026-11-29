package ca.vinaitsolution.vinamedic.suivi.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ListeTravailId;

import java.util.Optional;

/** Listes de travail du tenant (VM-09). L'écriture d'une liste existante est conditionnelle à la version lue (ADR 0040). */
public interface ListeTravailRepository {

    /**
     * Ajoute la liste sous verrou du tenant : le comptage et l'insertion se suivent pour deux créations simultanées.
     *
     * @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.NomListeDejaUtilise  si le nom est pris dans le tenant
     * @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.ListesTropNombreuses si le tenant compte déjà
     *                                                                                {@value ListeTravail#MAXIMUM_PAR_TENANT} listes
     */
    void ajouter(ListeTravail liste);

    /**
     * @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si une autre écriture a pris la version
     * @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.NomListeDejaUtilise          si le nom est pris dans le tenant
     */
    void enregistrer(ListeTravail liste, VersionAgregat versionLue);

    Optional<ListeTravail> parId(LocataireId locataire, ListeTravailId id);

    long nombre(LocataireId locataire);
}
