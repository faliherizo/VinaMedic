package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.ModifierAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DescriptionAntimicrobienValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AntimicrobienIntrouvable;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;

import java.util.Optional;

/**
 * Renomme ou reclasse un antimicrobien (VM-01, CA-2 ; EF-02), sur la version lue seulement (EF-03, ADR 0040) ; rend la nouvelle
 * version. Tous les écrans lisent la nouvelle description sans redéploiement.
 */
public class ModifierAntimicrobienGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final Horloge horloge;

    public ModifierAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens, Horloge horloge) {
        this.antimicrobiens = antimicrobiens;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "pharmacie.antimicrobien.modifier", objet = "id")
    public VersionAgregat traiter(ModifierAntimicrobienCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Antimicrobien.Description> description = DescriptionAntimicrobienValidator.description(erreurs,
                commande.libelles(), commande.abreviation(), commande.codeAtc());
        erreurs.verifier();
        Antimicrobien antimicrobien = antimicrobiens.parId(commande.locataire(), commande.id())
                .orElseThrow(AntimicrobienIntrouvable::new);
        antimicrobien.decrire(description.orElseThrow(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        antimicrobiens.decrire(antimicrobien, commande.versionLue());
        return antimicrobien.revision().version();
    }
}
