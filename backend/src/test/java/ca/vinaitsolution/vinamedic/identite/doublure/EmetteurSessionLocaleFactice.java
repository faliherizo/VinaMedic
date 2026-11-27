package ca.vinaitsolution.vinamedic.identite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.EmetteurSessionLocale;
import ca.vinaitsolution.vinamedic.identite.application.vue.SessionLocaleVue;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.time.Duration;
import java.time.Instant;

/** Doublure de l'émetteur : jeton lisible « tenant/sujet/génération », mêmes règles d'échéance que l'émetteur RS256. */
public final class EmetteurSessionLocaleFactice implements EmetteurSessionLocale {

    private final Horloge horloge;
    private final Duration dureeMaximale;

    public EmetteurSessionLocaleFactice(Horloge horloge, Duration dureeMaximale) {
        this.horloge = horloge;
        this.dureeMaximale = dureeMaximale;
    }

    @Override
    public SessionLocaleVue emettre(LocataireId locataire, SujetUtilisateur sujet, int generation, Duration duree) {
        Instant echeance = horloge.maintenant().plus(duree.compareTo(dureeMaximale) < 0 ? duree : dureeMaximale);
        return new SessionLocaleVue(locataire.valeur() + "/" + sujet.valeur() + "/" + generation, echeance);
    }
}
