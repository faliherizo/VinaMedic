package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerRetraitCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.MotifReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;

import java.util.Optional;

/**
 * Annule le retrait de surveillance programmé (VM-01-R, CA-3 ; ADR 0057) : la dernière période redevient en cours ; motif exigé,
 * sur la version lue. Rend la nouvelle version.
 */
public class AnnulerRetraitGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final Horloge horloge;

    public AnnulerRetraitGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.surveillance.annuler-retrait", objet = "id")
    public VersionAgregat traiter(AnnulerRetraitCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<MotifReprise> motif = erreurs.champ(() -> new MotifReprise(commande.motif()));
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        Reprise reprise = antimicrobien.annulerRetrait(new CirconstancesReprise(motif.orElseThrow(), horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant())));
        antimicrobiens.reprendre(antimicrobien, commande.versionLue(), reprise);
        return antimicrobien.revision().version();
    }
}
