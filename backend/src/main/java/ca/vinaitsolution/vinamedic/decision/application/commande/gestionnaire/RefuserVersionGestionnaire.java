package ca.vinaitsolution.vinamedic.decision.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.commande.RefuserVersionCommande;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinamedic.decision.domaine.port.RegleRepository;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;

/** Refuse un brouillon, motif obligatoire (P6) : il ne s'appliquera jamais ; un autre brouillon peut être rédigé. */
public class RefuserVersionGestionnaire {

    private final RegleRepository regles;
    private final Horloge horloge;

    public RefuserVersionGestionnaire(RegleRepository regles, Horloge horloge) {
        this.regles = regles;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "decision.regle.refuser", objet = "id")
    public VersionAgregat traiter(RefuserVersionCommande commande) {
        RegleDepistage regle = regles.parId(commande.locataire(), commande.id()).orElseThrow(RegleIntrouvable::new);
        VersionRegle refusee = regle.refuser(commande.numero(), commande.motif(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        regles.deciderVersion(regle, commande.versionLue(), refusee);
        return regle.revision().version();
    }
}
