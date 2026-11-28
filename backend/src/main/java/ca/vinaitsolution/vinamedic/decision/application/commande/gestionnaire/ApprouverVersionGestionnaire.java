package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.ApprouverVersionCommande;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

/**
 * Approuve un brouillon (P6, quatre yeux) : par une autre personne que son auteur, avant sa date d'effet ; la version s'applique
 * dès cette date (EF-23).
 */
public class ApprouverVersionGestionnaire {

    private final RegleRepository regles;
    private final Horloge horloge;

    public ApprouverVersionGestionnaire(RegleRepository regles, Horloge horloge) {
        this.regles = regles;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "decision.regle.approuver", objet = "id")
    public VersionAgregat traiter(ApprouverVersionCommande commande) {
        RegleDepistage regle = regles.parId(commande.locataire(), commande.id()).orElseThrow(RegleIntrouvable::new);
        VersionRegle approuvee = regle.approuver(commande.numero(), horloge.aujourdhui(),
                new Modification(commande.versionLue(), commande.approbateur(), horloge.maintenant()));
        regles.deciderVersion(regle, commande.versionLue(), approuvee);
        return regle.revision().version();
    }
}
