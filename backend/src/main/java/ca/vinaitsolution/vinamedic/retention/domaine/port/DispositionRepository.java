package ca.vinaitsolution.vinamedic.retention.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.DispositionId;

import java.util.Optional;

/** Demandes de disposition du tenant (MT-08 c) : ajout, relecture, approbation ; rien ne se supprime. */
public interface DispositionRepository {

    void ajouter(Disposition disposition);

    Optional<Disposition> charger(LocataireId locataire, DispositionId disposition);

    void mettreAJour(Disposition disposition);
}
