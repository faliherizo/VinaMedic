package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CorrigerDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DoseDesigneeValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CirconstancesReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.MotifReprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Reprise;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.util.Optional;

/**
 * Corrige une DDD déjà en vigueur (VM-01-R, CA-2 ; ADR 0057) : quantité et unité nouvelles (unité prise dans le catalogue désigné,
 * comme à la définition), même voie, même date d'effet, motif exigé, sur la version lue. La consommation de la période où elle est
 * en vigueur se recalcule à la lecture suivante. Rend la nouvelle version.
 */
public class CorrigerDddGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final DoseDesigneeValidator doses;
    private final Horloge horloge;

    public CorrigerDddGestionnaire(AntimicrobienRepository antimicrobiens, DoseDesigneeValidator doses, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.doses = doses;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.ddd.corriger", objet = "id")
    public VersionAgregat traiter(CorrigerDddCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<VoieAdministration> voie = erreurs.champ(() -> new VoieAdministration(commande.dose().voie()));
        Optional<QuantiteDdd> quantite = erreurs.champ(() -> new QuantiteDdd(commande.dose().quantite()));
        Optional<UniteDose> unite = erreurs.champ(() -> new UniteDose(commande.dose().unite()));
        Optional<DateEffet> effetDu = erreurs.champ(() -> new DateEffet(commande.dose().effetDu()));
        Optional<MotifReprise> motif = erreurs.champ(() -> new MotifReprise(commande.motif()));
        doses.verifier(erreurs, commande.locataire(), Optional.empty(), unite);
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        Reprise reprise = antimicrobien.corrigerDdd(new DddReference(voie.orElseThrow(), quantite.orElseThrow(), unite.orElseThrow(),
                effetDu.orElseThrow().valeur()), new CirconstancesReprise(motif.orElseThrow(), horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant())));
        antimicrobiens.reprendre(antimicrobien, commande.versionLue(), reprise);
        return antimicrobien.revision().version();
    }
}
