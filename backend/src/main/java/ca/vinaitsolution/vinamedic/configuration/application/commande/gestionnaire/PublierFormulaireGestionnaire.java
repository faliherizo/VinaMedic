package ca.vinaitsolution.vinamedic.configuration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.configuration.application.commande.PublierFormulaireCommande;
import ca.vinaitsolution.vinamedic.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinamedic.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinamedic.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinamedic.configuration.domaine.valeur.Signature;

/** Publie le brouillon d'un formulaire par une autre personne que son auteur (MT-06 b, règle 3, CA-3). */
public class PublierFormulaireGestionnaire {

    private final FormulaireRepository formulaires;
    private final Horloge horloge;

    public PublierFormulaireGestionnaire(FormulaireRepository formulaires, Horloge horloge) {
        this.formulaires = formulaires;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "configuration.formulaire.publier", objet = "formulaire")
    public void traiter(PublierFormulaireCommande commande) {
        Formulaire formulaire = formulaires.charger(commande.locataire(), new FormulaireId(commande.formulaire()))
                .orElseThrow(FormulaireIntrouvable::new);
        formulaire.publier(new Signature(commande.approbateur(), horloge.maintenant()));
        formulaires.mettreAJour(formulaire);
    }
}
