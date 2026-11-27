package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.PlacerSousSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;

/** Ouvre une période de surveillance de la molécule (VM-01, CA-4 ; EF-24). */
public class PlacerSousSurveillanceGestionnaire {

    private final AntimicrobienRepository antimicrobiens;

    public PlacerSousSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @ModificationConfiguration(domaine = "pharmacie.surveillance.placer", objet = "id")
    public void traiter(PlacerSousSurveillanceCommande commande) {
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        antimicrobien.placerSousSurveillance(commande.effetDu());
        antimicrobiens.mettreAJour(antimicrobien);
    }
}
