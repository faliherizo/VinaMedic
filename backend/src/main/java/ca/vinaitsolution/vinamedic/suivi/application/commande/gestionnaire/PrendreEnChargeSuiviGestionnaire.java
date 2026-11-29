package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinamedic.commun.application.vue.PersonneHabiliteeVue;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;
import ca.vinaitsolution.vinamedic.suivi.application.commande.PrendreEnChargeSuiviCommande;
import ca.vinaitsolution.vinamedic.suivi.application.service.EcritureSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.SuiviUsager;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.DestinataireNonHabilite;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.PatientInconnu;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.ActionDatee;

import java.util.Optional;

/**
 * Prend en charge le suivi d'un usager du tenant (EF-17, CA-7) : pour l'auteur, ou pour une personne habilitée
 * ({@value PorteeListes#GERER}, compte actif ; sinon 422). Écriture et journalisation dans la même unité de travail ; un usager déjà
 * suivi est un conflit (409).
 */
public class PrendreEnChargeSuiviGestionnaire {

    private final RepertoirePatients patients;
    private final PersonnesHabilitees personnes;
    private final EcritureSuivi ecriture;
    private final Horloge horloge;

    public PrendreEnChargeSuiviGestionnaire(RepertoirePatients patients, PersonnesHabilitees personnes, EcritureSuivi ecriture,
                                            Horloge horloge) {
        this.patients = patients;
        this.personnes = personnes;
        this.ecriture = ecriture;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(PrendreEnChargeSuiviCommande commande) {
        if (!patients.existe(commande.locataire(), commande.usager().valeur().toString())) {
            throw new PatientInconnu();
        }
        Acteur responsable = commande.destinataire().map(destinataire -> personnes.parId(commande.locataire(), destinataire,
                        PorteeListes.GERER).map(PersonneHabiliteeVue::sujet).map(Acteur::new).orElseThrow(DestinataireNonHabilite::new))
                .orElse(commande.auteur());
        SuiviUsager.Changement changement = SuiviUsager.prendreEnCharge(commande.locataire(), commande.usager(), responsable,
                new ActionDatee(commande.auteur(), horloge.maintenant()));
        return ecriture.appliquer(changement, Optional.empty());
    }
}
