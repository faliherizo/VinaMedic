package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RetirerDeLaSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;

/**
 * Clôt la période de surveillance en cours à une date postérieure à son début, au plus tôt aujourd'hui : la molécule cesse
 * d'alerter ce jour-là (VM-01, CA-4 ; EF-24).
 */
public class RetirerDeLaSurveillanceGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final Horloge horloge;

    public RetirerDeLaSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.surveillance.retirer", objet = "id")
    public void traiter(RetirerDeLaSurveillanceCommande commande) {
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        VersionAgregat lue = antimicrobien.revision().version();
        PeriodeSurveillance close = antimicrobien.retirerDeLaSurveillance(commande.effetDu(), horloge.aujourdhui(),
                new Modification(lue, commande.auteur(), horloge.maintenant()));
        antimicrobiens.cloreSurveillance(antimicrobien, lue, close);
    }
}
