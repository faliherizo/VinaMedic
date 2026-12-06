package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Valeurs des axes demandés qui identifient une ligne du résultat ; un axe non demandé reste vide. */
public record CleLigne(Optional<UUID> installation, Optional<UUID> unite, Optional<String> molecule, Optional<String> classeAtc,
                       Optional<String> voie, Optional<Medecin> medecin) implements Comparable<CleLigne> {

    private static final Comparator<CleLigne> ORDRE = Comparator
            .comparing(CleLigne::installation, Comparator.comparing(o -> o.map(UUID::toString).orElse("")))
            .thenComparing(CleLigne::unite, Comparator.comparing(o -> o.map(UUID::toString).orElse("")))
            .thenComparing(CleLigne::molecule, Comparator.comparing(o -> o.orElse("")))
            .thenComparing(CleLigne::classeAtc, Comparator.comparing(o -> o.orElse("")))
            .thenComparing(CleLigne::voie, Comparator.comparing(o -> o.orElse("")))
            .thenComparing(CleLigne::medecin, Comparator.comparing(o -> o.map(Medecin::identifiant).orElse("")));

    public CleLigne {
        Objects.requireNonNull(installation, "installation");
        Objects.requireNonNull(unite, "unite");
        Objects.requireNonNull(molecule, "molecule");
        Objects.requireNonNull(classeAtc, "classeAtc");
        Objects.requireNonNull(voie, "voie");
        Objects.requireNonNull(medecin, "medecin");
    }

    /** Clé d'une dose attribuée à ce lieu, de cette molécule, par sa voie et de son prescripteur, selon les axes demandés. */
    public static CleLigne de(Set<AxeRegroupement> axes, Lieu lieu, Molecule molecule, Dose dose) {
        return new CleLigne(
                selon(axes, AxeRegroupement.INSTALLATION, Optional.of(lieu.installation())),
                selon(axes, AxeRegroupement.UNITE, Optional.of(lieu.unite())),
                selon(axes, AxeRegroupement.MOLECULE, Optional.of(molecule.code())),
                selon(axes, AxeRegroupement.CLASSE_ATC, molecule.classeAtc()),
                selon(axes, AxeRegroupement.VOIE, Optional.of(dose.voie())),
                selon(axes, AxeRegroupement.MEDECIN, dose.medecin()));
    }

    /** Clé d'un lieu seul (ventilation par lieux, consommation nulle comprise). */
    public static CleLigne duLieu(Set<AxeRegroupement> axes, Lieu lieu) {
        return new CleLigne(selon(axes, AxeRegroupement.INSTALLATION, Optional.of(lieu.installation())),
                selon(axes, AxeRegroupement.UNITE, Optional.of(lieu.unite())), Optional.empty(), Optional.empty(),
                Optional.empty(), Optional.empty());
    }

    @Override
    public int compareTo(CleLigne autre) {
        return ORDRE.compare(this, autre);
    }

    private static <T> Optional<T> selon(Set<AxeRegroupement> axes, AxeRegroupement axe, Optional<T> valeur) {
        return axes.contains(axe) ? valeur : Optional.empty();
    }
}
