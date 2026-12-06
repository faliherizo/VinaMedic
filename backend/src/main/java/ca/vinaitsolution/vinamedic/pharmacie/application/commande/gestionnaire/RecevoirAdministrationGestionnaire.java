package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescripteur;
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
 * Verse une administration reçue à l'historique en ajout seul (VM-04, ADR 0042). Clé de l'administration : connecteur et
 * identifiant chez la source. Un ajout déjà en vigueur est ignoré (aucun double compte, même sous un autre MSH-10) ; un ajout
 * d'une administration déjà reçue puis annulée est refusé (jamais de « résurrection ») ; une correction clôt la ligne en vigueur
 * par une nouvelle ligne. L'unicité en base tranche deux réceptions simultanées ; chaque ligne ajoutée publie
 * {@code AdministrationEnregistree} dans la même transaction.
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
        OrigineAdministration origine = origine(recue.source());
        Optional<Administration> enVigueur = administrations.enVigueur(locataire, origine.cle());
        Optional<Administration> ligne = ActionAdministration.depuis(recue.action()) == ActionAdministration.AJOUT
                ? ajout(locataire, recue, new Recu(origine, enVigueur)) : Optional.of(correction(locataire, recue, enVigueur));
        ligne.ifPresent(nouvelle -> {
            administrations.ajouter(nouvelle);
            outils.publicateur().publier(nouvelle.evenement());
        });
        return ligne.isPresent();
    }

    /** Provenance de la dose reçue et ligne déjà en vigueur pour la même administration chez la source. */
    private record Recu(OrigineAdministration origine, Optional<Administration> enVigueur) {
    }

    private Optional<Administration> ajout(LocataireId locataire, AdministrationRecueVue recue, Recu recu) {
        if (!recue.estAdministree() || recu.enVigueur().isPresent()) {
            return Optional.empty();
        }
        if (administrations.estDejaRecue(locataire, recu.origine().cle())) {
            throw AdministrationRefusee.dejaAnnulee();
        }
        return Optional.of(Administration.recue(new Administration.Identite(nouvelId(), locataire), recu.origine(),
                faits(locataire, recue), outils.horloge().maintenant()));
    }

    /** Remplacement d'une dose administrée ; annulation explicite, ou remplacement par une dose finalement non donnée. */
    private Administration correction(LocataireId locataire, AdministrationRecueVue recue, Optional<Administration> enVigueur) {
        Administration originale = enVigueur.orElseThrow(AdministrationRefusee::originaleInconnue);
        boolean estAnnulation = ActionAdministration.depuis(recue.action()) == ActionAdministration.ANNULATION
                || !recue.estAdministree();
        String controle = recue.source().controle();
        return estAnnulation ? originale.annuleePar(nouvelId(), controle, outils.horloge().maintenant())
                : originale.remplaceePar(nouvelId(), controle, faits(locataire, recue), outils.horloge().maintenant());
    }

    private static OrigineAdministration origine(AdministrationRecueVue.Source source) {
        return new OrigineAdministration(new OrigineAdministration.CleSource(source.connecteur(), source.identifiant()),
                source.systeme(), source.controle());
    }

    private Administration.Faits faits(LocataireId locataire, AdministrationRecueVue recue) {
        return new Administration.Faits(new PatientRef(UUID.fromString(recue.patientId())),
                recue.sejourId().map(sejour -> new SejourRef(UUID.fromString(sejour))), traduction.traduire(locataire, recue),
                recue.administreeLe(), new Prescription(recue.frequence(), recue.ordonnance(),
                recue.prescripteur().map(prescripteur -> new Prescripteur(prescripteur.identifiant(), prescripteur.nom()))));
    }

    private AdministrationId nouvelId() {
        return new AdministrationId(outils.generateur().nouveau());
    }
}
