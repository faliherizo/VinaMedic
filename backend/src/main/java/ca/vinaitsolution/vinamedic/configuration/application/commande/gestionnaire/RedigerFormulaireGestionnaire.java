package ca.vinaitsolution.vinamedic.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.configuration.application.commande.RedigerFormulaireCommande;
import ca.vinaitsolution.vinamedic.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinamedic.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinamedic.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.Signature;

/** Rédige le brouillon courant, ou la version suivante d'un formulaire publié (MT-06 b, règle 2). */
public class RedigerFormulaireGestionnaire {

    private final FormulaireRepository formulaires;
    private final FabriqueChampsGestionnaire fabrique;
    private final Horloge horloge;

    public RedigerFormulaireGestionnaire(FormulaireRepository formulaires, FabriqueChampsGestionnaire fabrique, Horloge horloge) {
        this.formulaires = formulaires;
        this.fabrique = fabrique;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "configuration.formulaire.rediger", objet = "formulaire")
    public void traiter(RedigerFormulaireCommande commande) {
        Formulaire formulaire = formulaires.charger(commande.locataire(), new FormulaireId(commande.formulaire()))
                .orElseThrow(FormulaireIntrouvable::new);
        formulaire.rediger(fabrique.champs(commande.locataire(), commande.champs()), new Signature(commande.auteur(), horloge.maintenant()));
        formulaires.mettreAJour(formulaire);
    }
}
