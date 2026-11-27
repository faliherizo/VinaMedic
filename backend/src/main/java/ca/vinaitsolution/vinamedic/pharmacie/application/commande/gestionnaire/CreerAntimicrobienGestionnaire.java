package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.CreerAntimicrobienCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.validator.DescriptionAntimicrobienValidator;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;

import java.util.Optional;

/** Ajoute un antimicrobien au référentiel du tenant (VM-01, CA-1) ; l'unicité du code est garantie par la base (409). */
public class CreerAntimicrobienGestionnaire {

    private final AntimicrobienRepository antimicrobiens;
    private final GenerateurIdentifiant generateur;

    public CreerAntimicrobienGestionnaire(AntimicrobienRepository antimicrobiens, GenerateurIdentifiant generateur) {
        this.antimicrobiens = antimicrobiens;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "pharmacie.antimicrobien.creer")
    public AntimicrobienId traiter(CreerAntimicrobienCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeAntimicrobien> code = erreurs.champ(() -> new CodeAntimicrobien(commande.code()));
        Optional<Antimicrobien.Description> description = DescriptionAntimicrobienValidator.description(erreurs,
                commande.libelles(), commande.abreviation(), commande.codeAtc());
        erreurs.verifier();
        Antimicrobien antimicrobien = Antimicrobien.nouveau(new Antimicrobien.Identite(new AntimicrobienId(generateur.nouveau()),
                commande.locataire(), code.orElseThrow()), description.orElseThrow());
        antimicrobiens.ajouter(antimicrobien);
        return antimicrobien.id();
    }
}
