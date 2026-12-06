package ca.vinaitsolution.vinamedic.pharmacie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Administration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AdministrationId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.OrigineAdministration;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.Prescription;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.SejourRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Administrations d'essai (VM-04) : une dose de 4,5 G IV toutes les 8 heures, reçue de GESPHARX. */
public final class AdministrationFabrique {

    public static final String SYSTEME = "GESPHARX";
    public static final String CONNECTEUR = "GESPHARX-HULL";
    public static final Instant RECUE_LE = Instant.parse("2026-11-27T13:00:00Z");
    public static final LocalDateTime MATIN = LocalDateTime.parse("2026-11-27T08:00");

    private AdministrationFabrique() {
    }

    public static DoseAdministree dose(Antimicrobien antimicrobien, String quantite) {
        return new DoseAdministree(antimicrobien.id(), antimicrobien.identite().code(),
                new QuantiteAdministree(new BigDecimal(quantite)), new UniteDose("G"), new VoieAdministration("IV"));
    }

    public static Administration.Faits faits(PatientRef patient, Antimicrobien antimicrobien, LocalDateTime administreeLe) {
        return new Administration.Faits(patient, Optional.of(new SejourRef(UUID.randomUUID())), dose(antimicrobien, "4.5"),
                administreeLe, new Prescription(Optional.of("Q8H"), Optional.of("ORD-77"), Optional.empty()));
    }

    /** Clé de l'administration {@code identifiant} reçue par le connecteur d'essai. */
    public static OrigineAdministration.CleSource cle(String identifiant) {
        return new OrigineAdministration.CleSource(CONNECTEUR, identifiant);
    }

    /** Ajout reçu par le message {@code controle}, pour l'administration {@code identifiant} chez la source. */
    public static Administration ajout(Administration.Faits faits, LocataireId locataire, String identifiant) {
        return Administration.recue(new Administration.Identite(new AdministrationId(UUID.randomUUID()), locataire),
                new OrigineAdministration(cle(identifiant), SYSTEME, "MSG-" + identifiant), faits, RECUE_LE);
    }
}
