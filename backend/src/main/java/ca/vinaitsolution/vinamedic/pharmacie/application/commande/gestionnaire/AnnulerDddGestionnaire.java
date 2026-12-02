package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.AnnulerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.MotifReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.util.Optional;

/**
 * Annule une DDD qui n'a pas encore pris effet (VM-01-R, CA-1 ; ADR 0057) : motif exigé, sur la version lue (ADR 0040) ; la
 * reprise est inscrite au journal des reprises dans la transaction qui retire la DDD, et consignée au journal de configuration.
 * Rend la nouvelle version.
 */
public class AnnulerDddGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final Horloge horloge;

    public AnnulerDddGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.ddd.annuler", objet = "id")
    public VersionAgregat traiter(AnnulerDddCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<VoieAdministration> voie = erreurs.champ(() -> new VoieAdministration(commande.voie()));
        Optional<DateEffet> effetDu = erreurs.champ(() -> new DateEffet(commande.effetDu()));
        Optional<MotifReprise> motif = erreurs.champ(() -> new MotifReprise(commande.motif()));
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        Reprise reprise = antimicrobien.annulerDdd(new Reprise.Echeance(voie, effetDu.orElseThrow().valeur()),
                new CirconstancesReprise(motif.orElseThrow(), horloge.aujourdhui(), new Modification(commande.versionLue(),
                        commande.auteur(), horloge.maintenant())));
        antimicrobiens.reprendre(antimicrobien, commande.versionLue(), reprise);
        return antimicrobien.revision().version();
    }
}
