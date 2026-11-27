package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RetirerDeLaSurveillanceCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;

/** Clôt la période de surveillance en cours à une date : la molécule cesse d'alerter ce jour-là (VM-01, CA-4 ; EF-24). */
public class RetirerDeLaSurveillanceGestionnaire {

    private final AntimicrobienRepository antimicrobiens;

    public RetirerDeLaSurveillanceGestionnaire(AntimicrobienRepository antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @ModificationConfiguration(domaine = "pharmacie.surveillance.retirer", objet = "id")
    public void traiter(RetirerDeLaSurveillanceCommande commande) {
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        antimicrobien.retirerDeLaSurveillance(commande.effetDu());
        antimicrobiens.mettreAJour(antimicrobien);
    }
}
