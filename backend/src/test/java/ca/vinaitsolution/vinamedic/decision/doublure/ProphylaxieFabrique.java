package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ActeChirurgical;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Objets de l'antibioprophylaxie pour les essais (VM-11) : chirurgie d'avant-hier 8 h – 10 h, jour de l'évaluation fixe. */
public final class ProphylaxieFabrique {

    public static final LocalDateTime INCISION = DecisionFabrique.AUJOURDHUI.minusDays(2).atTime(8, 0);
    public static final LocalDateTime FIN = INCISION.plusHours(2);
    public static final String TYPE = "ORTHO-PTH";
    public static final Acteur SAISISSEUR = new Acteur("saisisseur");

    private ProphylaxieFabrique() {
    }

    public static ActeChirurgical acte(String type, LocalDateTime incision) {
        return new ActeChirurgical(new ChirurgieId(UUID.randomUUID()), type, incision, incision.plusHours(2));
    }

    public static ActeChirurgical acte() {
        return acte(TYPE, INCISION);
    }

    public static Prise prise(String molecule, LocalDateTime le) {
        return new Prise(molecule, "J01DB04", "IV", le, BigDecimal.ONE, "G");
    }

    public static ContexteUsager contexte(List<Prise> prises, List<ActeChirurgical> actes) {
        return new ContexteUsager(new PatientRef(UUID.randomUUID()), DecisionFabrique.AUJOURDHUI, prises, List.of(), actes, List.of());
    }

    /** Paramètres communs (fenêtre de 7 jours, tous types) et paramètres propres. */
    public static Parametres parametres(String... nomsEtValeurs) {
        Map<String, String> valeurs = new HashMap<>();
        valeurs.put("fenetreJours", "7");
        for (int rang = 0; rang < nomsEtValeurs.length; rang += 2) {
            valeurs.put(nomsEtValeurs[rang], nomsEtValeurs[rang + 1]);
        }
        return new Parametres(valeurs);
    }

    /** Cas saisi par le saisisseur au type {@value #TYPE}, de l'incision d'avant-hier. */
    public static Chirurgie chirurgie(LocataireId locataire, PatientRef patient) {
        return Chirurgie.saisir(new Chirurgie.Identite(new ChirurgieId(UUID.randomUUID()), locataire, patient),
                new Chirurgie.Faits(TYPE, INCISION, FIN, Chirurgie.SAISIE), new Chirurgie.Saisie(new Signature(SAISISSEUR,
                        DecisionFabrique.MAINTENANT), DecisionFabrique.AUJOURDHUI, List.of(TYPE)));
    }
}
