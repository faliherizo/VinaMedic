package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Abreviation;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAtc;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DddReference;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Libelles;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteDdd;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/** Antimicrobiens d'essai : données fictives, construites par les objets valeur du domaine. */
public final class AntimicrobienFabrique {

    public static final LocalDate REVISION_2019 = LocalDate.parse("2019-01-01");
    public static final LocalDate REVISION_2026 = LocalDate.parse("2026-01-01");

    private AntimicrobienFabrique() {
    }

    public static Antimicrobien.Description description(String abreviation, String codeAtc) {
        return new Antimicrobien.Description(new Libelles(Map.of("fr-CA", "Pipéracilline-tazobactam",
                "en-CA", "Piperacillin-tazobactam")), new Abreviation(abreviation), new CodeAtc(codeAtc));
    }

    public static Antimicrobien antimicrobien(LocataireId locataire, String code) {
        return Antimicrobien.nouveau(new Antimicrobien.Identite(new AntimicrobienId(UUID.randomUUID()), locataire,
                new CodeAntimicrobien(code)), description("PIP-TAZO", "J01CR05"));
    }

    public static DddReference ddd(String voie, String quantite, LocalDate effetDu) {
        return new DddReference(new VoieAdministration(voie), new QuantiteDdd(new BigDecimal(quantite)), new UniteDose("g"),
                effetDu);
    }

    /** Antimicrobien du tenant avec deux DDD IV datées (2019, 2026), une DDD PO, et une surveillance close puis rouverte. */
    public static Antimicrobien historise(LocataireId locataire, String code) {
        Antimicrobien antimicrobien = antimicrobien(locataire, code);
        antimicrobien.definirDdd(ddd("IV", "14", REVISION_2019));
        antimicrobien.definirDdd(ddd("IV", "12.5", REVISION_2026));
        antimicrobien.definirDdd(ddd("PO", "2", REVISION_2019));
        antimicrobien.placerSousSurveillance(LocalDate.parse("2024-01-01"));
        antimicrobien.retirerDeLaSurveillance(LocalDate.parse("2025-01-01"));
        antimicrobien.placerSousSurveillance(LocalDate.parse("2026-03-01"));
        return antimicrobien;
    }
}
