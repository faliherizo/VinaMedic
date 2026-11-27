package ca.vinaitsolution.vinamedic.laboratoire.domaine.entite;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.CorrectionAttendue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.PatientDifferent;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.ResultatIntrouvable;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.exception.VersionsEpuisees;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Résultat de laboratoire et ses versions (ST-01 bis, règle 6) : il naît préliminaire ou final, n'est que corrigé une fois
 * définitif, ne change jamais de patient ; chaque réception acceptée ajoute une version, les précédentes restent consultables.
 */
public final class Resultat {

    public static final int VERSIONS_MAXIMALES = 50;

    private final ResultatId id;
    private final LocataireId locataire;
    private final Rattachement rattachement;
    private final List<VersionResultat> versions;

    /** Patient et identité chez la source, fixés à la première réception. */
    public record Rattachement(PatientRef patient, OrigineResultat origine) {

        public Rattachement {
            Objects.requireNonNull(patient, "patient");
            Objects.requireNonNull(origine, "origine");
        }
    }

    public Resultat(ResultatId id, LocataireId locataire, Rattachement rattachement, List<VersionResultat> versions) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.rattachement = Objects.requireNonNull(rattachement, "rattachement");
        if (versions.isEmpty()) {
            throw new IllegalArgumentException("Un résultat a au moins une version");
        }
        this.versions = new ArrayList<>(versions);
    }

    /** Première réception : une correction d'un résultat inconnu est refusée. */
    public static Resultat recevoir(ResultatId id, LocataireId locataire, Rattachement rattachement,
                                    VersionResultat premiere) {
        if (premiere.statut() == StatutResultat.CORRIGE) {
            throw new ResultatIntrouvable();
        }
        return new Resultat(id, locataire, rattachement, List.of(premiere));
    }

    public void reviser(PatientRef patient, VersionResultat version) {
        if (!rattachement.patient().equals(patient)) {
            throw new PatientDifferent();
        }
        if (courante().statut().estDefinitif() && version.statut() != StatutResultat.CORRIGE) {
            throw new CorrectionAttendue();
        }
        if (versions.size() >= VERSIONS_MAXIMALES) {
            throw new VersionsEpuisees();
        }
        versions.add(version);
    }

    public VersionResultat courante() {
        return versions.getLast();
    }

    public ResultatId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Rattachement rattachement() {
        return rattachement;
    }

    public List<VersionResultat> versions() {
        return List.copyOf(versions);
    }
}
