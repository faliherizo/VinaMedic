package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.AnnulerChirurgieCommande;
import ca.vinaitsolution.vinamedic.decision.application.port.UniteDeTravail;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.ChirurgieIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.ChirurgieRepository;

import java.time.Instant;

/**
 * Annulation motivée d'un cas chirurgical saisi par erreur (EF-28), sur la version lue (ADR 0040) ; l'usager est réinscrit au
 * dépistage dans la même transaction. Une alerte déjà émise n'est pas close d'office : le pharmacien la traite (ADR 0048).
 */
public class AnnulerChirurgieGestionnaire {

    private final ChirurgieRepository chirurgies;
    private final UniteDeTravail unite;
    private final PublicateurEvenements publicateur;
    private final Horloge horloge;

    public AnnulerChirurgieGestionnaire(ChirurgieRepository chirurgies, UniteDeTravail unite, PublicateurEvenements publicateur,
                                        Horloge horloge) {
        this.chirurgies = chirurgies;
        this.unite = unite;
        this.publicateur = publicateur;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(AnnulerChirurgieCommande commande) {
        return unite.executer(() -> {
            Chirurgie chirurgie = chirurgies.parId(commande.locataire(), commande.id()).orElseThrow(ChirurgieIntrouvable::new);
            Instant maintenant = horloge.maintenant();
            chirurgie.annuler(commande.motif(), new Modification(commande.versionLue(), commande.auteur(), maintenant));
            chirurgies.annuler(chirurgie);
            publicateur.publier(chirurgie.evenement(maintenant));
            return chirurgie.revision().version();
        });
    }
}
