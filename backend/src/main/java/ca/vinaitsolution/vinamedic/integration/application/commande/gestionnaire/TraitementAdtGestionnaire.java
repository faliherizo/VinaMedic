package ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.EvenementNonPrisEnCharge;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.FusionAValider;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.UniteInconnue;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ContexteCliniqueTransmis;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdt;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.parcours.application.port.EnregistrementParcours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AdmissionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.AnnulationVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CompletionVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PassageVue;

import java.util.Map;
import java.util.Optional;

/**
 * Applique un événement ADT (ST-01, règles 3, 4, 7 ; ST-04 : annulations A12, A13 ; VM-20 : inscription A04, annulation A11) par les ports publiés des modules organisation, patient et parcours.
 * L'unité est résolue avant toute écriture (une unité inconnue n'enregistre rien) ; le patient est rapproché par empreinte
 * et créé s'il est inconnu ; une ambiguïté ou une fusion n'est jamais appliquée.
 */
public class TraitementAdtGestionnaire {

    /** Nature du mouvement que chaque événement d'annulation vise (A11 : l'admission, donc le séjour entier — ADR 0063). */
    private static final Map<String, String> ANNULATIONS = Map.of("A11", "ADMISSION", "A12", "TRANSFERT", "A13", "SORTIE");

    private final RepertoireInstallations installations;
    private final RapprochementPatientGestionnaire rapprochement;
    private final EnregistrementParcours parcours;

    public TraitementAdtGestionnaire(RepertoireInstallations installations, RapprochementPatientGestionnaire rapprochement,
                                     EnregistrementParcours parcours) {
        this.installations = installations;
        this.rapprochement = rapprochement;
        this.parcours = parcours;
    }

    public StatutMessage appliquer(Connecteur connecteur, MessageAdt message) {
        LocataireId locataire = connecteur.locataire();
        String installation = connecteur.parametres().installation().toString();
        MessageAdt.Visite visite = message.visite();
        switch (message.evenement()) {
            case "A01", "A04" -> admettre(connecteur, message);
            case "A02" -> {
                parcours.passer(locataire, new PassageVue(installation, visite.numero(),
                        Optional.of(unite(locataire, installation, visite)), visite.moment()));
                completer(connecteur, visite);
            }
            case "A03" -> parcours.passer(locataire, new PassageVue(installation, visite.numero(), Optional.empty(),
                    visite.moment()));
            case "A11", "A12", "A13" -> annuler(connecteur, visite, ANNULATIONS.get(message.evenement()));
            case "A08" -> {
                return !visite.contexte().estVide() && completer(connecteur, visite) ? StatutMessage.TRAITE : StatutMessage.SANS_EFFET;
            }
            case "A40" -> throw new FusionAValider();
            default -> throw new EvenementNonPrisEnCharge();
        }
        return StatutMessage.TRAITE;
    }

    /**
     * Admission (A01) ou inscription d'un usager externe ou à l'urgence (A04, VM-20 : Med-Urge, Stat-Urgence, eClinibase) : un
     * séjour qui commence dans l'unité transmise.
     */
    private void admettre(Connecteur connecteur, MessageAdt message) {
        LocataireId locataire = connecteur.locataire();
        String installation = connecteur.parametres().installation().toString();
        MessageAdt.Visite visite = message.visite();
        String unite = unite(locataire, installation, visite);
        parcours.admettre(locataire, new AdmissionVue(rapprochement.rapprocher(connecteur, message.patient()),
                installation, visite.numero(), unite, visite.moment(), new AdmissionVue.Profil(connecteur.parametres().systemeSource(),
                message.patient().sexe(), message.patient().naissance())));
        completer(connecteur, visite);
    }

    /** Annulation du dernier mouvement de cette nature (A11 : admission, le séjour entier ; A12 : transfert ; A13 : sortie). */
    private void annuler(Connecteur connecteur, MessageAdt.Visite visite, String nature) {
        parcours.annuler(connecteur.locataire(), new AnnulationVue(connecteur.parametres().installation().toString(), visite.numero(),
                nature, visite.moment()));
    }

    /** ST-16 a : contexte clinique de la visite, codes du système source du connecteur ; sans contexte, rien n'est transmis. */
    private boolean completer(Connecteur connecteur, MessageAdt.Visite visite) {
        ContexteCliniqueTransmis contexte = visite.contexte();
        if (contexte.estVide()) {
            return false;
        }
        return parcours.completer(connecteur.locataire(), new CompletionVue(connecteur.parametres().installation().toString(), visite.numero(),
                connecteur.parametres().systemeSource(), new CompletionVue.Clinique(
                contexte.medecinTraitant().map(medecin -> new CompletionVue.Medecin(medecin.code(), medecin.nom())), contexte.specialite(),
                contexte.raisonAdmission(), contexte.diagnostic().map(diagnostic -> new CompletionVue.Diagnostic(diagnostic.code(),
                diagnostic.libelle(), diagnostic.systeme())))));
    }

    private String unite(LocataireId locataire, String installation, MessageAdt.Visite visite) {
        return visite.unite().flatMap(code -> installations.unite(locataire, installation, code))
                .map(unite -> unite.id().toString()).orElseThrow(UniteInconnue::new);
    }
}
