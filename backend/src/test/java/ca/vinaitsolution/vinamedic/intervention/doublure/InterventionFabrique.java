package ca.vinaitsolution.vinamedic.intervention.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.intervention.domaine.entite.Intervention;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.AlerteRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.EntreeHistorique;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.InterventionId;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Saisie;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Suivi;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Données d'essai des interventions : jour, instant, auteurs, saisies types. */
public final class InterventionFabrique {

    public static final LocalDate AUJOURDHUI = LocalDate.parse("2026-06-15");
    public static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    public static final Acteur PHARMACIENNE = new Acteur("pharmacienne");
    public static final Acteur MEDECIN = new Acteur("medecin");
    public static final CodeValeur DESESCALADE = new CodeValeur("DESESCALADE");
    public static final CodeValeur ARRET = new CodeValeur("ARRET");
    public static final CodeValeur ACCEPTEE = new CodeValeur("ACCEPTEE");
    public static final CodeValeur REFUSEE = new CodeValeur("REFUSEE");
    public static final Texte RECOMMANDATION = new Texte("Passer à la ceftriaxone");

    private InterventionFabrique() {
    }

    public static Intervention.Identite identite(LocataireId locataire) {
        return new Intervention.Identite(new InterventionId(UUID.randomUUID()), locataire, new PatientRef(UUID.randomUUID()),
                Optional.empty());
    }

    public static Intervention.Identite identite(LocataireId locataire, PatientRef patient, AlerteRef alerte) {
        return new Intervention.Identite(new InterventionId(UUID.randomUUID()), locataire, patient, Optional.of(alerte));
    }

    public static Intervention consignee(LocataireId locataire) {
        return consignee(identite(locataire));
    }

    public static Intervention consignee(Intervention.Identite identite) {
        return Intervention.consigner(identite, new Saisie(DESESCALADE, RECOMMANDATION, Optional.empty()),
                new EntreeHistorique.Ecriture(MAINTENANT, PHARMACIENNE), AUJOURDHUI);
    }

    public static Modification modification(Intervention intervention, Acteur auteur) {
        return new Modification(intervention.revision().version(), auteur, MAINTENANT.plusSeconds(60));
    }

    public static Suivi suivi(LocalDate date, CodeValeur resultat) {
        return new Suivi(date, new Texte("Prescripteur joint"), Optional.of(resultat));
    }
}
