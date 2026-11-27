package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.ModifierAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DescriptionAntimicrobienValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;

import java.util.Optional;

/** Renomme ou reclasse un antimicrobien (VM-01, CA-2 ; EF-02) : tous les écrans lisent la nouvelle description sans redéploiement. */
public class ModifierAntimicrobienGestionnaire {

    private final AntimicrobienRepository antimicrobiens;

    public ModifierAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens) {
        this.antimicrobiens = antimicrobiens;
    }

    @ModificationConfiguration(domaine = "pharmacie.antimicrobien.modifier", objet = "id")
    public void traiter(ModifierAntimicrobienCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Antimicrobien.Description> description = DescriptionAntimicrobienValidator.description(erreurs,
                commande.libelles(), commande.abreviation(), commande.codeAtc());
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        antimicrobien.decrire(description.orElseThrow());
        antimicrobiens.mettreAJour(antimicrobien);
    }
}
