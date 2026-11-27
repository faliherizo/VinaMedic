package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Doublure des sessions locales en vigueur (suite de contrat) : génération, utilisateur actif, mode local actif. */
public final class SessionsLocalesFixes implements SessionsLocales {

    private record Etat(int generation, boolean estUtilisateurActif, boolean estModeActif) {
    }

    private final Map<List<Object>, Etat> comptes = new HashMap<>();

    public void preparer(LocataireId locataire, SessionsLocalesContrat.Compte compte) {
        comptes.put(List.of(locataire, compte.sujet()), new Etat(compte.generation(), compte.estUtilisateurActif(),
                compte.estModeActif()));
    }

    @Override
    public boolean estEnVigueur(LocataireId locataire, String sujet, int generation) {
        Etat etat = comptes.get(List.of(locataire, sujet));
        return etat != null && etat.generation() == generation && etat.estUtilisateurActif() && etat.estModeActif();
    }
}
