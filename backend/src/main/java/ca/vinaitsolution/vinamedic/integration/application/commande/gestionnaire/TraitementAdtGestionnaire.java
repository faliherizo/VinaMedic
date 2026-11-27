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

import java.util.Optional;

/**
 * Applique un événement ADT (ST-01, règles 3, 4, 7 ; ST-04 : annulations A12, A13) par les ports publiés des modules organisation, patient et parcours.
 * L'unité est résolue avant toute écriture (une unité inconnue n'enregistre rien) ; le patient est rapproché par empreinte
 * et créé s'il est inconnu ; une ambiguïté ou une fusion n'est jamais appliquée.
 */
public class TraitementAdtGestionnaire {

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
            case "A01" -> {
                String unite = unite(locataire, installation, visite);
                parcours.admettre(locataire, new AdmissionVue(rapprochement.rapprocher(connecteur, message.patient()),
                        installation, visite.numero(), unite, visite.moment(), new AdmissionVue.Profil(connecteur.parametres().systemeSource(),
                        message.patient().sexe(), message.patient().naissance())));
                completer(connecteur, visite);
            }
            case "A02" -> {
                parcours.passer(locataire, new PassageVue(installation, visite.numero(),
                        Optional.of(unite(locataire, installation, visite)), visite.moment()));
                completer(connecteur, visite);
            }
            case "A03" -> parcours.passer(locataire, new PassageVue(installation, visite.numero(), Optional.empty(),
                    visite.moment()));
            case "A12" -> parcours.annuler(locataire, new AnnulationVue(installation, visite.numero(), "TRANSFERT",
                    visite.moment()));
            case "A13" -> parcours.annuler(locataire, new AnnulationVue(installation, visite.numero(), "SORTIE",
                    visite.moment()));
            case "A08" -> {
                return !visite.contexte().estVide() && completer(connecteur, visite) ? StatutMessage.TRAITE : StatutMessage.SANS_EFFET;
            }
            case "A40" -> throw new FusionAValider();
            default -> throw new EvenementNonPrisEnCharge();
        }
        return StatutMessage.TRAITE;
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
