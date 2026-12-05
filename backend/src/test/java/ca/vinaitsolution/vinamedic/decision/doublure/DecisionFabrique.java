package ca.vinaitsolution.vinamedic.decision.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContexteUsager;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Prise;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ResultatAntibiogramme;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Objets du dépistage pour les essais : jour et instant fixes, rédacteur et approbateur distincts. */
public final class DecisionFabrique {

    public static final LocalDate AUJOURDHUI = LocalDate.parse("2026-06-15");
    public static final Instant MAINTENANT = Instant.parse("2026-06-15T14:00:00Z");
    public static final Acteur REDACTEUR = new Acteur("redacteur");
    public static final Acteur APPROBATEUR = new Acteur("approbateur");
    public static final TexteBilingue SUGGESTION = TexteBilingue.de("Réévaluer le traitement", Optional.of("Reassess"));
    public static final TexteBilingue LIBELLES = TexteBilingue.de("Durée de traitement", Optional.empty());

    private DecisionFabrique() {
    }

    public static ContenuRegle contenu(TypeCritere strategie, Map<String, String> parametres, LocalDate effetDu) {
        return new ContenuRegle(strategie, new Parametres(parametres), "URGENTE", effetDu, SUGGESTION, 7, true);
    }

    public static ContenuRegle dureeMax(int jours, LocalDate effetDu) {
        return contenu(TypeCritere.DUREE_DEPASSEE, Map.of("dureeMaxJours", String.valueOf(jours)), effetDu);
    }

    /** Ajustement rénal (VM-17) : molécules visées, analyse du catalogue, seuil et fenêtre de 3 jours. */
    public static ContenuRegle ajustementRenal(String molecules, String seuil, LocalDate effetDu) {
        return contenu(TypeCritere.AJUSTEMENT_RENAL, Map.of("molecules", molecules, "analyse", "CREAT", "seuil", seuil,
                "fenetreJours", "3"), effetDu);
    }

    /** Règle et son premier brouillon, rédigés aujourd'hui par le rédacteur. */
    public static RegleDepistage brouillon(LocataireId locataire, String code, ContenuRegle contenu) {
        return RegleDepistage.nouvelle(new RegleDepistage.Identite(new RegleId(UUID.randomUUID()), locataire, new CodeRegle(code)),
                LIBELLES, new RegleDepistage.PremierBrouillon(contenu, new Signature(REDACTEUR, MAINTENANT), AUJOURDHUI));
    }

    /** Règle dont le premier brouillon est approuvé par l'approbateur. */
    public static RegleDepistage approuvee(LocataireId locataire, String code, ContenuRegle contenu) {
        RegleDepistage regle = brouillon(locataire, code, contenu);
        regle.approuver(1, AUJOURDHUI, modification(regle, APPROBATEUR));
        return regle;
    }

    public static Modification modification(RegleDepistage regle, Acteur auteur) {
        return new Modification(regle.revision().version(), auteur, MAINTENANT);
    }

    public static Modification modification(Alerte alerte, Acteur auteur) {
        return new Modification(alerte.revision().version(), auteur, MAINTENANT);
    }

    public static Emission emission(String molecule) {
        return new Emission(1, TypeCritere.DUREE_DEPASSEE, new PrioriteAlerte("URGENTE", 1),
                new Motif("decision.motif.duree-depassee", Map.of("molecule", molecule)), SUGGESTION);
    }

    public static Alerte alerte(LocataireId locataire, PatientRef patient, RegleId regle) {
        return Alerte.emettre(new Alerte.Identite(new AlerteId(UUID.randomUUID()), new CleAlerte(locataire, patient, regle)),
                emission("MERO"), AUJOURDHUI, MAINTENANT);
    }

    public static Prise prise(String molecule, LocalDate jour) {
        return new Prise(molecule, "J01DH02", "IV", jour.atTime(8, 0), new BigDecimal("1"), "G");
    }

    public static Prise prise(String molecule, String voie, LocalDate jour, String quantite) {
        return new Prise(molecule, "J01DH02", voie, jour.atTime(8, 0), new BigDecimal(quantite), "G");
    }

    /** Prises quotidiennes d'une molécule, du jour {@code debut} au jour {@code fin} inclus. */
    public static List<Prise> quotidiennes(String molecule, String voie, LocalDate debut, LocalDate fin) {
        return debut.datesUntil(fin.plusDays(1)).map(jour -> prise(molecule, voie, jour, "1")).toList();
    }

    public static ContexteUsager contexte(List<Prise> prises, List<ResultatAntibiogramme> antibiogrammes) {
        return new ContexteUsager(new PatientRef(UUID.randomUUID()), AUJOURDHUI, prises, antibiogrammes);
    }
}
