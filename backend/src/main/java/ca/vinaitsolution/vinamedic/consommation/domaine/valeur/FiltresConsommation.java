package ca.vinaitsolution.vinamedic.consommation.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * Population d'un calcul (EF-04) : filtres combinés en ET, valeurs d'un même filtre en OU ; un filtre vide ne restreint rien. Au
 * plus {@value #VALEURS_MAXIMUM} valeurs par filtre ; toutes les erreurs sont rapportées en une fois, champ par champ.
 */
public record FiltresConsommation(Set<UUID> installations, Set<UUID> unites, Set<String> molecules, Set<String> classesAtc,
                                  Set<String> voies, Set<String> medecins) {

    public static final int VALEURS_MAXIMUM = 50;
    static final String TROP_DE_VALEURS = "consommation.filtre.trop-de-valeurs";
    static final String MOLECULE_INVALIDE = "consommation.filtre.molecule-invalide";
    static final String CLASSE_INVALIDE = "consommation.filtre.classe-atc-invalide";
    static final String VOIE_INVALIDE = "consommation.filtre.voie-invalide";
    private static final Pattern PREFIXE_ATC = Pattern.compile("[A-Z]([0-9]{2}([A-Z]([A-Z]([0-9]{2})?)?)?)?");

    public FiltresConsommation {
        installations = Set.copyOf(installations);
        unites = Set.copyOf(unites);
        molecules = Set.copyOf(molecules);
        classesAtc = Set.copyOf(classesAtc);
        voies = Set.copyOf(voies);
        medecins = Set.copyOf(medecins);
        List<ErreurChamp> erreurs = new ArrayList<>();
        borner(erreurs, "installation", installations);
        borner(erreurs, "unite", unites);
        verifier(erreurs, "molecule", molecules, new Forme(CodeDimension::estValide, MOLECULE_INVALIDE));
        verifier(erreurs, "classeAtc", classesAtc, new Forme(prefixe -> PREFIXE_ATC.matcher(prefixe).matches(), CLASSE_INVALIDE));
        verifier(erreurs, "voie", voies, new Forme(CodeDimension::estValide, VOIE_INVALIDE));
        verifier(erreurs, "medecin", medecins, new Forme(Medecin::estValide, Medecin.INVALIDE));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    public static FiltresConsommation aucun() {
        return new FiltresConsommation(Set.of(), Set.of(), Set.of(), Set.of(), Set.of(), Set.of());
    }

    /** La molécule (code et code ATC) appartient-elle à la population des molécules demandées ? */
    public boolean retient(Molecule molecule) {
        return (molecules.isEmpty() || molecules.contains(molecule.code()))
                && (classesAtc.isEmpty() || classesAtc.stream().anyMatch(molecule::appartientA));
    }

    /** Un filtre de lieu restreint-il la population ? Une administration hors séjour connu n'y est alors pas attribuable. */
    public boolean restreintLesLieux() {
        return !installations.isEmpty() || !unites.isEmpty();
    }

    /** Un filtre de molécule ou de classe ATC restreint-il les antimicrobiens lus ? */
    public boolean restreintLesMolecules() {
        return !molecules.isEmpty() || !classesAtc.isEmpty();
    }

    /** Sous un filtre de médecin, une dose sans prescripteur transmis n'appartient pas à la population (VM-18). */
    public boolean retientMedecin(Optional<Medecin> medecin) {
        return medecins.isEmpty() || medecin.filter(prescripteur -> medecins.contains(prescripteur.identifiant())).isPresent();
    }

    public boolean retientVoie(String voie) {
        return voies.isEmpty() || voies.contains(voie);
    }

    public boolean retient(Lieu lieu) {
        return (installations.isEmpty() || installations.contains(lieu.installation()))
                && (unites.isEmpty() || unites.contains(lieu.unite()));
    }

    private static void borner(List<ErreurChamp> erreurs, String champ, Set<?> valeurs) {
        if (valeurs.size() > VALEURS_MAXIMUM) {
            erreurs.add(new ErreurChamp(champ, TROP_DE_VALEURS));
        }
    }

    private static void verifier(List<ErreurChamp> erreurs, String champ, Set<String> valeurs, Forme forme) {
        borner(erreurs, champ, valeurs);
        if (!valeurs.stream().allMatch(forme.test())) {
            erreurs.add(new ErreurChamp(champ, forme.code()));
        }
    }

    /** Forme attendue des valeurs d'un filtre et code d'erreur qui la nomme. */
    private record Forme(Predicate<String> test, String code) {
    }
}
