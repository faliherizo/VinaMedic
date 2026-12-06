package ca.vinaitsolution.vinamedic.suivi.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.ChampFiltre;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Filtres combinés des usagers d'une liste de travail (EF-17, VM-26) : médecin traitant, motif d'admission et spécialité, codes reçus
 * de l'ADT (au plus 20 caractères, longueur des colonnes du séjour). Filtres en ET, valeurs d'un même filtre en OU, filtre vide : aucune
 * restriction ; un usager sans la donnée reçue ne répond pas au filtre qui la porte. Au plus {@value ChampFiltre#VALEURS_MAXIMUM}
 * valeurs par filtre.
 */
public record FiltresUsagersListe(Set<String> medecins, Set<String> motifs, Set<String> specialites) {

    static final String TROP_DE_VALEURS = "suivi.liste-travail.filtre.trop-de-valeurs";
    static final String CODE_INVALIDE = "suivi.liste-travail.filtre.code-invalide";
    /** Longueur seule (tout caractère, saut de ligne compris) : un code trop long est refusé comme tel. */
    private static final Pattern CODE_ADT = Pattern.compile("(?s).{1,20}");
    /** Caractères imprimables seulement : un code portant un caractère de contrôle est refusé pour sa forme, pas sa longueur. */
    private static final Pattern IMPRIMABLE = Pattern.compile("\\P{Cntrl}*");
    static final ChampFiltre MEDECIN = new ChampFiltre("medecin", CODE_ADT, "suivi.liste-travail.filtre.code-trop-long",
            TROP_DE_VALEURS);
    static final ChampFiltre MOTIF = new ChampFiltre("motif", CODE_ADT, "suivi.liste-travail.motif-trop-long", TROP_DE_VALEURS);
    static final ChampFiltre SPECIALITE = new ChampFiltre("specialite", CODE_ADT, "suivi.liste-travail.filtre.code-trop-long",
            TROP_DE_VALEURS);
    // Déclaré après les champs : son constructeur s'en sert à l'initialisation de la classe.
    public static final FiltresUsagersListe AUCUN = new FiltresUsagersListe(Set.of(), Set.of(), Set.of());

    /** @throws ValidationEchouee nommant chaque champ refusé (trop de valeurs, code trop long, caractère de contrôle) */
    public FiltresUsagersListe {
        medecins = Set.copyOf(medecins);
        motifs = Set.copyOf(motifs);
        specialites = Set.copyOf(specialites);
        List<ErreurChamp> erreurs = new ArrayList<>();
        MEDECIN.verifier(medecins, erreurs);
        MOTIF.verifier(motifs, erreurs);
        SPECIALITE.verifier(specialites, erreurs);
        imprimables(MEDECIN.nom(), medecins, erreurs);
        imprimables(MOTIF.nom(), motifs, erreurs);
        imprimables(SPECIALITE.nom(), specialites, erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    /** Filtres saisis (paramètres de la requête) ; les valeurs vides sont ignorées, les autres débarrassées des espaces autour. */
    public static FiltresUsagersListe saisis(Set<String> medecins, Set<String> motifs, Set<String> specialites) {
        return new FiltresUsagersListe(ChampFiltre.nonVides(medecins), ChampFiltre.nonVides(motifs), ChampFiltre.nonVides(specialites));
    }

    /** L'usager (codes reçus de son séjour, absents s'il n'en a pas) répond-il à chacun des filtres ? */
    public boolean retient(Optional<String> medecin, Optional<String> motif, Optional<String> specialite) {
        return retient(medecins, medecin) && retient(motifs, motif) && retient(specialites, specialite);
    }

    private static void imprimables(String champ, Set<String> valeurs, List<ErreurChamp> erreurs) {
        if (!valeurs.stream().allMatch(valeur -> IMPRIMABLE.matcher(valeur).matches())) {
            erreurs.add(new ErreurChamp(champ, CODE_INVALIDE));
        }
    }

    private static boolean retient(Set<String> valeurs, Optional<String> recu) {
        return valeurs.isEmpty() || recu.filter(valeurs::contains).isPresent();
    }
}
