package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.JeuCumulReference;
import io.cucumber.java.fr.Étantdonné;

import java.util.UUID;

/**
 * Antibiogrammes cumulés (VM-14 : EF-18). Jeu : {@code antibiogrammes-cumules.json}. Les antibiogrammes du jeu de référence de la
 * fiche (§ 6 : premier semestre 2026, E. coli et S. aureus, premiers isolats et doublons) sont posés par le dépôt, comme les reçoit
 * la réception Softmic (fonctionnalité 17) ; le calcul, les filtres, les paramètres et les exports passent par l'API.
 */
public class EtapesAntibiogrammesCumules {

    private final Monde monde;
    private final AntibiogrammeRepository antibiogrammes;

    public EtapesAntibiogrammesCumules(Monde monde, AntibiogrammeRepository antibiogrammes) {
        this.monde = monde;
        this.antibiogrammes = antibiogrammes;
    }

    @Étantdonné("les antibiogrammes reçus au premier semestre 2026, ceux d'un autre organisme compris")
    public void leJeuDeReference() {
        JeuCumulReference.enregistrer(new LocataireId(monde.locataire()), new LocataireId(UUID.randomUUID()), antibiogrammes::ajouter,
                antibiogrammes::ajouterVersion);
    }
}
