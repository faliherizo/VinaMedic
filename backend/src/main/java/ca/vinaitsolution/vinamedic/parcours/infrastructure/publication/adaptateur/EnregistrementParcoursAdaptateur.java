package ca.vinaitsolution.vinamedic.parcours.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.parcours.application.commande.CompleterSejourCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.CompleterSejourGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.commande.AdmettreCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.AnnulerCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.PasserCommande;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.AdmettreGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.AnnulerGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.commande.gestionnaire.PasserGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.port.EnregistrementParcours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;
import org.springframework.stereotype.Component;

/** Implémente le port publié en déléguant aux cas d'utilisation du module. */
@Component
public class EnregistrementParcoursAdaptateur implements EnregistrementParcours {

    private final AdmettreGestionnaire admission;
    private final PasserGestionnaire passage;
    private final AnnulerGestionnaire annulation;
    private final CompleterSejourGestionnaire completion;

    public EnregistrementParcoursAdaptateur(AdmettreGestionnaire admission, PasserGestionnaire passage,
                                            AnnulerGestionnaire annulation, CompleterSejourGestionnaire completion) {
        this.admission = admission;
        this.passage = passage;
        this.annulation = annulation;
        this.completion = completion;
    }

    @Override
    public boolean completer(LocataireId locataire, CompletionVue completee) {
        return completion.traiter(new CompleterSejourCommande(locataire, completee));
    }

    @Override
    public void admettre(LocataireId locataire, AdmissionVue admise) {
        admission.traiter(new AdmettreCommande(locataire, admise));
    }

    @Override
    public void passer(LocataireId locataire, PassageVue passe) {
        passage.traiter(new PasserCommande(locataire, passe));
    }

    @Override
    public void annuler(LocataireId locataire, AnnulationVue annulee) {
        annulation.traiter(new AnnulerCommande(locataire, annulee));
    }
}
