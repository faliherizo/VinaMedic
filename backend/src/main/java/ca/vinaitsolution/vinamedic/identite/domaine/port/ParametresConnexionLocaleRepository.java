package ca.vinaitsolution.vinamedic.identite.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresConnexionLocale;

import java.util.Optional;

/** Paramètres de la connexion locale : un jeu par tenant, remplacé d'un bloc. */
public interface ParametresConnexionLocaleRepository {

    void enregistrer(ParametresConnexionLocale parametres);

    Optional<ParametresConnexionLocale> charger(LocataireId locataire);
}
