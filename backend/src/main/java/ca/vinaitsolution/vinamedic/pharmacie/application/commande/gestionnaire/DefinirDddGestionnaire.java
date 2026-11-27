package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DefinirDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DoseDesigneeValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DateEffet;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Ajoute une DDD datée à une voie (VM-01, CA-3 ; EF-19) : voie et unité prises dans les catalogues désignés, date d'effet au plus
 * tôt aujourd'hui ; les DDD antérieures restent en vigueur pour le passé, et rien n'est réécrit (ajout seul, ADR 0041). Préparée
 * sur la version lue par ce gestionnaire : une écriture concurrente validée avant répond 409 (ADR 0040).
 */
public class DefinirDddGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final DoseDesigneeValidator doses;
    private final Horloge horloge;

    public DefinirDddGestionnaire(AntimicrobienRepository antimicrobiens, DoseDesigneeValidator doses, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.doses = doses;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.ddd.definir", objet = "id")
    public void traiter(DefinirDddCommande commande) {
        LocalDate aujourdhui = horloge.aujourdhui();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<VoieAdministration> voie = erreurs.champ(() -> new VoieAdministration(commande.voie()));
        Optional<QuantiteDdd> quantite = erreurs.champ(() -> new QuantiteDdd(commande.quantite()));
        Optional<UniteDose> unite = erreurs.champ(() -> new UniteDose(commande.unite()));
        erreurs.champ(() -> DateEffet.auPlusTotLe(commande.effetDu(), aujourdhui));
        doses.verifier(erreurs, commande.locataire(), voie, unite);
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        VersionAgregat lue = antimicrobien.revision().version();
        DddReference ddd = new DddReference(voie.orElseThrow(), quantite.orElseThrow(), unite.orElseThrow(), commande.effetDu());
        antimicrobien.definirDdd(ddd, aujourdhui, new Modification(lue, commande.auteur(), horloge.maintenant()));
        antimicrobiens.ajouterDdd(antimicrobien, lue, ddd);
    }
}
