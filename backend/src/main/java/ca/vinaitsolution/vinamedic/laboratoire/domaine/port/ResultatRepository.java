package ca.vinaitsolution.vinamedic.laboratoire.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;

import java.util.Optional;

public interface ResultatRepository {

    void ajouter(Resultat resultat);

    void mettreAJour(Resultat resultat);

    Optional<Resultat> parOrigine(LocataireId locataire, OrigineResultat origine);
}
