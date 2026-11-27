package ca.vinaitsolution.vinamedic.laboratoire.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.commande.RecevoirResultatCommande;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ResultatRecuVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.evenement.ResultatRecu;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;

import java.util.Optional;
import java.util.UUID;

/**
 * Réception d'un résultat (ST-01 bis, règles 5 et 6) : traduction, création du résultat ou ajout d'une version, puis publication
 * de {@link ResultatRecu} pour l'évaluation de surveillance (ST-03), dans la même unité de travail.
 */
public class RecevoirResultatGestionnaire {

    private final ResultatRepository resultats;
    private final TraductionResultatGestionnaire traduction;
    private final Services services;

    /** Services techniques injectés : identifiants, horloge, publication des événements. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge, PublicateurEvenements publicateur) {
    }

    public RecevoirResultatGestionnaire(ResultatRepository resultats, TraductionResultatGestionnaire traduction,
                                        Services services) {
        this.resultats = resultats;
        this.traduction = traduction;
        this.services = services;
    }

    public void traiter(RecevoirResultatCommande commande) {
        LocataireId locataire = commande.locataire();
        ResultatRecuVue recu = commande.resultat();
        OrigineResultat origine = new OrigineResultat(recu.systemeSource(), recu.identifiantSource());
        PatientRef patient = new PatientRef(UUID.fromString(recu.patientId()));
        VersionResultat version = new VersionResultat(StatutResultat.valueOf(recu.statut()),
                recu.sejourId().map(sejour -> new SejourRef(UUID.fromString(sejour))),
                traduction.constats(locataire, recu), services.horloge().maintenant());
        Resultat resultat = enregistrer(locataire, new Resultat.Rattachement(patient, origine), version);
        services.publicateur().publier(new ResultatRecu(locataire, resultat.id().valeur(), patient.valeur(),
                version.sejour().map(SejourRef::valeur), version.constats().specimen().valeur(),
                version.constats().organismes().stream().map(ValeurRef::valeur).toList(), version.constats().preleveLe()));
    }

    private Resultat enregistrer(LocataireId locataire, Resultat.Rattachement rattachement, VersionResultat version) {
        Optional<Resultat> existant = resultats.parOrigine(locataire, rattachement.origine());
        if (existant.isPresent()) {
            existant.get().reviser(rattachement.patient(), version);
            resultats.mettreAJour(existant.get());
            return existant.get();
        }
        Resultat nouveau = Resultat.recevoir(new ResultatId(services.generateur().nouveau()), locataire, rattachement, version);
        resultats.ajouter(nouveau);
        return nouveau;
    }
}
