package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.application.commande.RedigerVersionCommande;
import ca.vinaitsolution.vinamedic.decision.application.validator.ContenuRegleValidator;
import ca.vinaitsolution.vinamedic.decision.application.vue.VersionRedigeeVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

/** Rédige un nouveau brouillon de la règle (EF-23 : un seuil modifié par l'écran), sur la version lue (ADR 0040). */
public class RedigerVersionGestionnaire {

    private final RegleRepository regles;
    private final ContenuRegleValidator validateur;
    private final Horloge horloge;

    public RedigerVersionGestionnaire(RegleRepository regles, ContenuRegleValidator validateur, Horloge horloge) {
        this.regles = regles;
        this.validateur = validateur;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "decision.regle.rediger", objet = "id")
    public VersionRedigeeVue traiter(RedigerVersionCommande commande) {
        RegleDepistage regle = regles.parId(commande.locataire(), commande.id()).orElseThrow(RegleIntrouvable::new);
        ContenuRegle contenu = validateur.valider(commande.locataire(), commande.contenu(), new ErreursValidation());
        VersionRegle brouillon = regle.rediger(contenu, horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        regles.ajouterVersion(regle, commande.versionLue(), brouillon);
        return new VersionRedigeeVue(brouillon.numero(), regle.revision().version().numero());
    }
}
