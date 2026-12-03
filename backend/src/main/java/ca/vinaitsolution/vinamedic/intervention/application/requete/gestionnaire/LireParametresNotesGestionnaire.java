package ca.vinaitsolution.vinamedic.intervention.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.CertificatsEtablissement;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ParametresNotesVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;

/** Paramètres des notes du tenant (type d'identifiant imprimé comme NAM, stratégie de dépôt). */
public class LireParametresNotesGestionnaire {

    private final ParametresNotesRepository parametres;
    private final CertificatsEtablissement certificats;

    public LireParametresNotesGestionnaire(ParametresNotesRepository parametres, CertificatsEtablissement certificats) {
        this.parametres = parametres;
        this.certificats = certificats;
    }

    @ReferentielBorne
    public ParametresNotesVue traiter(LocataireId locataire) {
        ParametresNotes lus = parametres.lire(locataire);
        return new ParametresNotesVue(lus.typeAssuranceMaladie(), lus.depot().strategie().name(), lus.depot().destination(),
                new ParametresNotesVue.Signature(lus.signature().name(), certificats.courant(locataire)));
    }
}
