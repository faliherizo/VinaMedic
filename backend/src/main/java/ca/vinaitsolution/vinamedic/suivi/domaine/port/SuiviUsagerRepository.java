package ca.vinaitsolution.vinamedic.suivi.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.UsagerRef;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Suivis des usagers du tenant (EF-17) ; un par usager, versionné (ADR 0040). */
public interface SuiviUsagerRepository {

    /** @throws ca.vinaitsolution.vinamedic.suivi.domaine.exception.SuiviDejaPrisEnCharge si l'usager est déjà suivi */
    void ajouter(SuiviUsager suivi);

    /** @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.ModificationConcurrente si une autre écriture a pris la version */
    void enregistrer(SuiviUsager suivi, VersionAgregat versionLue);

    Optional<SuiviUsager> parUsager(LocataireId locataire, UsagerRef usager);

    /** Suivis de ces usagers (au plus une page de liste : bornée par l'appelant). */
    List<SuiviUsager> desUsagers(LocataireId locataire, Set<UsagerRef> usagers);
}
