package ca.vinaitsolution.vinamedic.configuration.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.configuration.domaine.entite.TableauDeBord;

import java.util.Optional;

/** Tableau de bord du tenant : une composition par tenant, remplacée à chaque définition. */
public interface TableauDeBordRepository {

    Optional<TableauDeBord> charger(LocataireId locataire);

    void enregistrer(TableauDeBord tableau);
}
