package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.DefinirDddCommande;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.util.Optional;

/** Ajoute une DDD datée à une voie (VM-01, CA-3 ; EF-19) : les DDD antérieures restent en vigueur pour le passé. */
public class DefinirDddGestionnaire {

    private final AntimicrobienRepository antimicrobiens;

    public DefinirDddGestionnaire(AntimicrobienRepository antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @ModificationConfiguration(domaine = "pharmacie.ddd.definir", objet = "id")
    public void traiter(DefinirDddCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<VoieAdministration> voie = erreurs.champ(() -> new VoieAdministration(commande.voie()));
        Optional<QuantiteDdd> quantite = erreurs.champ(() -> new QuantiteDdd(commande.quantite()));
        Optional<UniteDose> unite = erreurs.champ(() -> new UniteDose(commande.unite()));
        if (commande.effetDu() == null) {
            erreurs.ajouter("effetDu", DddReference.DATE_REQUISE);
        }
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        antimicrobien.definirDdd(new DddReference(voie.orElseThrow(), quantite.orElseThrow(), unite.orElseThrow(),
                commande.effetDu()));
        antimicrobiens.mettreAJour(antimicrobien);
    }
}
