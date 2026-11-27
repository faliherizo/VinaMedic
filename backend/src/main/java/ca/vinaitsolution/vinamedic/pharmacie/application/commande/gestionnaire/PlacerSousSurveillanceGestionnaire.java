package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.PlacerSousSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;

/** Ouvre une période de surveillance de la molécule, au plus tôt aujourd'hui (VM-01, CA-4 ; EF-24). */
public class PlacerSousSurveillanceGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final Horloge horloge;

    public PlacerSousSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.surveillance.placer", objet = "id")
    public void traiter(PlacerSousSurveillanceCommande commande) {
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        VersionAgregat lue = antimicrobien.revision().version();
        PeriodeSurveillance ouverte = antimicrobien.placerSousSurveillance(commande.effetDu(), horloge.aujourdhui(),
                new Modification(lue, commande.auteur(), horloge.maintenant()));
        antimicrobiens.ouvrirSurveillance(antimicrobien, lue, ouverte);
    }
}
