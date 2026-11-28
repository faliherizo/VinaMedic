package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.commande.RecevoirAdministrationCommande;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.ActionAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;

import java.util.Optional;
import java.util.UUID;

/**
 * Verse une administration reçue à l'historique en ajout seul (VM-04, ADR 0042) : un ajout déjà en vigueur est ignoré (aucun
 * double compte, même sous un autre MSH-10) ; une correction clôt la ligne en vigueur par une nouvelle ligne ; chaque ligne
 * ajoutée publie {@code AdministrationEnregistree} dans la même transaction.
 */
public class RecevoirAdministrationGestionnaire {

    private final AdministrationRepository administrations;
    private final TraductionAdministrationGestionnaire traduction;
    private final Outils outils;

    public RecevoirAdministrationGestionnaire(AdministrationRepository administrations,
                                              TraductionAdministrationGestionnaire traduction, Outils outils) {
        this.administrations = administrations;
        this.traduction = traduction;
        this.outils = outils;
    }

    /** Identifiants, horloge et publication injectés. */
    public record Outils(GenerateurIdentifiant generateur, Horloge horloge, PublicateurEvenements publicateur) {
    }

    public boolean traiter(RecevoirAdministrationCommande commande) {
        LocataireId locataire = commande.locataire();
        AdministrationRecueVue recue = commande.administration();
        AdministrationRecueVue.Source source = recue.source();
        Optional<Administration> enVigueur = administrations.enVigueur(locataire, source.systeme(), source.identifiant());
        Optional<Administration> ligne = ActionAdministration.valueOf(recue.action()) == ActionAdministration.AJOUT
                ? ajout(locataire, recue, enVigueur) : Optional.of(correction(locataire, recue, enVigueur));
        ligne.ifPresent(nouvelle -> {
            administrations.ajouter(nouvelle);
            outils.publicateur().publier(nouvelle.evenement());
        });
        return ligne.isPresent();
    }

    private Optional<Administration> ajout(LocataireId locataire, AdministrationRecueVue recue,
                                           Optional<Administration> enVigueur) {
        if (!recue.estAdministree() || enVigueur.isPresent()) {
            return Optional.empty();
        }
        AdministrationRecueVue.Source source = recue.source();
        return Optional.of(Administration.recue(new Administration.Identite(nouvelId(), locataire), new OrigineAdministration(source.systeme(),
                source.identifiant(), source.controle()), faits(locataire, recue), outils.horloge().maintenant()));
    }

    /** Remplacement d'une dose administrée ; annulation explicite, ou remplacement par une dose finalement non donnée. */
    private Administration correction(LocataireId locataire, AdministrationRecueVue recue, Optional<Administration> enVigueur) {
        Administration originale = enVigueur.orElseThrow(AdministrationRefusee::originaleInconnue);
        boolean estAnnulation = ActionAdministration.valueOf(recue.action()) == ActionAdministration.ANNULATION
                || !recue.estAdministree();
        String controle = recue.source().controle();
        return estAnnulation ? originale.annuleePar(nouvelId(), controle, outils.horloge().maintenant())
                : originale.remplaceePar(nouvelId(), controle, faits(locataire, recue), outils.horloge().maintenant());
    }

    private Administration.Faits faits(LocataireId locataire, AdministrationRecueVue recue) {
        return new Administration.Faits(new PatientRef(UUID.fromString(recue.patientId())),
                recue.sejourId().map(sejour -> new SejourRef(UUID.fromString(sejour))), traduction.traduire(locataire, recue),
                recue.administreeLe(), new Prescription(recue.frequence(), recue.ordonnance()));
    }

    private AdministrationId nouvelId() {
        return new AdministrationId(outils.generateur().nouveau());
    }
}
