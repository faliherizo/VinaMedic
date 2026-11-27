package ca.vinaitsolution.vinamedic.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.configuration.application.commande.CreerFormulaireCommande;
import ca.vinaitsolution.vinamedic.configuration.application.vue.SaisieFormulaireVue;
import ca.vinaitsolution.vinamedic.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinamedic.configuration.domaine.exception.CodeFormulaireDejaUtilise;
import ca.vinaitsolution.vinamedic.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.Signature;

import java.util.ArrayList;
import java.util.List;

/** Crée un formulaire (MT-06 b, règles 1 et 2) : code unique du tenant, libellé français, champs contrôlés ; version 1 en brouillon. */
public class CreerFormulaireGestionnaire {

    static final String CODE_INVALIDE = "configuration.formulaire.code-invalide";
    static final String LIBELLE_REQUIS = "configuration.formulaire.libelle-requis";

    private final FormulaireRepository formulaires;
    private final FabriqueChampsGestionnaire fabrique;
    private final Services services;

    /** Services techniques injectés : identifiants et horloge. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge) {
    }

    public CreerFormulaireGestionnaire(FormulaireRepository formulaires, FabriqueChampsGestionnaire fabrique, Services services) {
        this.formulaires = formulaires;
        this.fabrique = fabrique;
        this.services = services;
    }

    @ModificationConfiguration(domaine = "configuration.formulaire.creer")
    public FormulaireId traiter(CreerFormulaireCommande commande) {
        SaisieFormulaireVue saisie = commande.saisie();
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (saisie.code().filter(Formulaire::estCodeValide).isEmpty()) {
            erreurs.add(new ErreurChamp("code", CODE_INVALIDE));
        }
        if (saisie.libelles().getOrDefault(FabriqueChampsGestionnaire.FRANCAIS, "").isBlank()) {
            erreurs.add(new ErreurChamp("libelles", LIBELLE_REQUIS));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        List<ChampFormulaire> champs = fabrique.champs(commande.locataire(), saisie.champs());
        String code = saisie.code().orElseThrow();
        if (formulaires.lister(commande.locataire()).stream().anyMatch(existant -> existant.identite().code().equals(code))) {
            throw new CodeFormulaireDejaUtilise();
        }
        Formulaire formulaire = Formulaire.creer(new Formulaire.Identite(new FormulaireId(services.generateur().nouveau()),
                commande.locataire(), code), saisie.libelles(), champs, new Signature(commande.auteur(), services.horloge().maintenant()));
        formulaires.ajouter(formulaire);
        return formulaire.id();
    }
}
