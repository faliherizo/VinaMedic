package ca.vinaitsolution.vinamedic.microbiologie.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.AntibiogrammeId;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.NumeroIsolat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.OrigineAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.ResultatRef;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Antibiogramme d'un isolat d'un résultat de culture (VM-05) : un fait reçu, jamais modifié. Chaque réception qui change le contenu
 * ajoute une version (préliminaire, final, corrigé) ; les précédentes restent consultables, intactes (ADR 0043).
 */
public final class Antibiogramme {

    public static final int VERSIONS_MAXIMALES = 50;

    private final AntibiogrammeId id;
    private final LocataireId locataire;
    private final Rattachement rattachement;
    private final List<VersionAntibiogramme> versions;

    /** Usager, résultat, origine, isolat et installation du connecteur, fixés à la première réception. */
    public record Rattachement(PatientRef patient, ResultatRef resultat, OrigineAntibiogramme origine, NumeroIsolat isolat,
                               UUID installation) {

        public Rattachement {
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(resultat, "resultat");
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(isolat, "isolat");
            Objects.requireNonNull(installation, "installation");
        }
    }

    public Antibiogramme(AntibiogrammeId id, LocataireId locataire, Rattachement rattachement, List<VersionAntibiogramme> versions) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.rattachement = Objects.requireNonNull(rattachement, "rattachement");
        if (versions.isEmpty()) {
            throw new IllegalArgumentException("Un antibiogramme a au moins une version");
        }
        this.versions = new ArrayList<>(versions);
    }

    /** Première réception d'un isolat : version 1, quel que soit le statut (une correction peut apporter le premier antibiogramme). */
    public static Antibiogramme recevoir(AntibiogrammeId id, LocataireId locataire, Rattachement rattachement,
                                         VersionAntibiogramme.Reception reception) {
        return new Antibiogramme(id, locataire, rattachement, List.of(new VersionAntibiogramme(1, reception.statut(),
                reception.constats(), reception.recuLe())));
    }

    /**
     * Ajoute une version, sauf si le contenu est celui de la version courante (renvoi sans changement) ; rend {@code true} si une
     * version a été ajoutée.
     */
    public boolean reviser(VersionAntibiogramme.Reception reception) {
        if (courante().aLeMemeContenu(reception)) {
            return false;
        }
        if (courante().statut().estDefinitif() && reception.statut() == StatutAntibiogramme.PRELIMINAIRE) {
            throw new CorrectionAttendue();
        }
        if (versions.size() >= VERSIONS_MAXIMALES) {
            throw new VersionsEpuisees();
        }
        versions.add(new VersionAntibiogramme(versions.size() + 1, reception.statut(), reception.constats(), reception.recuLe()));
        return true;
    }

    /**
     * La culture définitive ne déclare plus l'isolat : une version de retrait, sans ligne, s'ajoute (l'antibiogramme cumulé ne le
     * compte plus) ; rend {@code false} s'il est déjà retiré.
     */
    public boolean retirer(Instant recuLe) {
        if (courante().statut() == StatutAntibiogramme.RETIRE) {
            return false;
        }
        if (versions.size() >= VERSIONS_MAXIMALES) {
            throw new VersionsEpuisees();
        }
        versions.add(new VersionAntibiogramme(versions.size() + 1, StatutAntibiogramme.RETIRE, courante().constats().sansLigne(),
                recuLe));
        return true;
    }

    public VersionAntibiogramme courante() {
        return versions.getLast();
    }

    public AntibiogrammeId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Rattachement rattachement() {
        return rattachement;
    }

    public List<VersionAntibiogramme> versions() {
        return List.copyOf(versions);
    }
}
