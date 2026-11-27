package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PeriodeSurveillance;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Antimicrobiens d'essai : données fictives, construites par les objets valeur du domaine. */
public final class AntimicrobienFabrique {

    /**
     * Dates de l'historique d'essai, toutes à venir : hors portée plateforme, la base refuse d'enregistrer une saisie qui prend
     * effet avant aujourd'hui (ADR 0041), et ces fixtures passent par le rôle applicatif.
     */
    public static final LocalDate DDD_INITIALE = LocalDate.parse("2089-01-01");
    public static final LocalDate DDD_REVISEE = LocalDate.parse("2096-01-01");
    public static final LocalDate SURVEILLANCE_CLOSE_DEBUT = LocalDate.parse("2094-01-01");
    public static final LocalDate SURVEILLANCE_CLOSE_FIN = LocalDate.parse("2095-01-01");
    public static final LocalDate SURVEILLANCE_EN_COURS = LocalDate.parse("2096-03-01");
    public static final String UNITE = "G";
    public static final Acteur AUTEUR = new Acteur("pharmacienne-a");
    public static final Acteur AUTRE_AUTEUR = new Acteur("pharmacien-b");
    public static final Instant CREE_LE = Instant.parse("2026-11-02T14:00:00Z");
    public static final Instant MODIFIE_LE = Instant.parse("2026-11-03T15:30:00Z");

    private AntimicrobienFabrique() {
    }

    public static Antimicrobien.Description description(String abreviation, String codeAtc) {
        return new Antimicrobien.Description(new Libelles(Map.of("fr-CA", "Pipéracilline-tazobactam",
                "en-CA", "Piperacillin-tazobactam")), new Abreviation(abreviation), new CodeAtc(codeAtc));
    }

    public static Antimicrobien.Identite identite(LocataireId locataire, String code) {
        return new Antimicrobien.Identite(new AntimicrobienId(UUID.randomUUID()), locataire, new CodeAntimicrobien(code));
    }

    public static Antimicrobien antimicrobien(LocataireId locataire, String code) {
        return Antimicrobien.nouveau(identite(locataire, code), description("PIP-TAZO", "J01CR05"), Revision.initiale(AUTEUR, CREE_LE));
    }

    public static DddReference ddd(String voie, String quantite, LocalDate effetDu) {
        return new DddReference(new VoieAdministration(voie), new QuantiteDdd(new BigDecimal(quantite)), new UniteDose(UNITE),
                effetDu);
    }

    /**
     * Antimicrobien reconstitué avec un historique : deux DDD IV datées (2089, 2096), une DDD PO (2089), une surveillance close
     * ([2094-01-01, 2095-01-01)) puis une en cours depuis le 2096-03-01 ; version initiale.
     */
    public static Antimicrobien historise(LocataireId locataire, String code) {
        return new Antimicrobien(identite(locataire, code), description("PIP-TAZO", "J01CR05"), new Antimicrobien.Historique(
                List.of(ddd("IV", "14", DDD_INITIALE), ddd("IV", "12.5", DDD_REVISEE), ddd("PO", "2", DDD_INITIALE)),
                List.of(new PeriodeSurveillance(SURVEILLANCE_CLOSE_DEBUT, Optional.of(SURVEILLANCE_CLOSE_FIN)),
                        PeriodeSurveillance.ouverteLe(SURVEILLANCE_EN_COURS))), Revision.initiale(AUTEUR, CREE_LE));
    }

    /** Modification préparée par l'autre auteur sur la version courante de l'antimicrobien lu. */
    public static Modification modification(Antimicrobien lu) {
        return new Modification(lu.revision().version(), AUTRE_AUTEUR, MODIFIE_LE);
    }
}
