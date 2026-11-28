package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AuthentificationSession;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PeriodeSession;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Duration;
import java.time.Instant;

/** Doublure de l'émetteur : jeton lisible « tenant/sujet/génération », mêmes règles d'échéance que l'émetteur RS256. */
public final class EmetteurSessionLocaleFactice implements EmetteurSessionLocale {

    private final Horloge horloge;
    private final Duration dureeMaximale;
    private int emissions;
    private AuthentificationSession derniere;

    public EmetteurSessionLocaleFactice(Horloge horloge, Duration dureeMaximale) {
        this.horloge = horloge;
        this.dureeMaximale = dureeMaximale;
    }

    @Override
    public SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, AuthentificationSession authentification,
                                    PeriodeSession periode) {
        Instant echeance = periode.echeance(horloge.maintenant(), dureeMaximale);
        emissions++;
        derniere = authentification;
        return new SessionLocaleVue(locataire.valeur() + "/" + authentification.methode().code()
                + (authentification.avecSecondFacteur() ? "+otp" : "") + "/" + sujet.valeur() + "/" + authentification.generation(), echeance);
    }

    /** Authentification de la dernière session émise (méthode, génération, second facteur). */
    public AuthentificationSession derniere() {
        return derniere;
    }

    /** Nombre de sessions émises : une connexion refusée n'en émet aucune. */
    public int emissions() {
        return emissions;
    }
}
