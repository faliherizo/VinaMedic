package ca.vinaitsolution.vinamedic.decision.domaine.valeur;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.ChampFiltre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Filtres combinés de la liste des alertes (EF-04, VM-26) : filtres en ET, valeurs d'un même filtre en OU ; un filtre vide ne
 * restreint rien. Au plus {@value ChampFiltre#VALEURS_MAXIMUM} valeurs par filtre ; toutes les erreurs sont rapportées en une fois,
 * champ par champ. L'unité est celle où l'usager séjourne aujourd'hui (ADR 0065), résolue par l'application.
 */
public record FiltresAlertes(Set<EtatAlerte> etats, Set<String> priorites, Set<String> regles, Set<UUID> unites) {

    static final String TROP_DE_VALEURS = "decision.alerte.filtre.trop-de-valeurs";
    static final ChampFiltre ETAT = new ChampFiltre("etat", Pattern.compile("[A-Z]{1,20}"), "decision.alerte.filtre.etat-invalide",
            TROP_DE_VALEURS);
    static final ChampFiltre PRIORITE = new ChampFiltre("priorite", Pattern.compile("[A-Za-z0-9._-]{1,40}"),
            "decision.alerte.filtre.priorite-invalide", TROP_DE_VALEURS);
    static final ChampFiltre REGLE = new ChampFiltre("regle", Pattern.compile("[A-Z0-9][A-Z0-9_-]{1,39}"),
            "decision.alerte.filtre.regle-invalide", TROP_DE_VALEURS);
    static final ChampFiltre UNITE = new ChampFiltre("unite",
            Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}"),
            "decision.alerte.filtre.unite-invalide", TROP_DE_VALEURS);
    // Déclaré après les champs : son constructeur s'en sert à l'initialisation de la classe.
    public static final FiltresAlertes AUCUN = new FiltresAlertes(Set.of(), Set.of(), Set.of(), Set.of());

    public FiltresAlertes {
        etats = Set.copyOf(etats);
        priorites = Set.copyOf(priorites);
        regles = Set.copyOf(regles);
        unites = Set.copyOf(unites);
        List<ErreurChamp> erreurs = new ArrayList<>();
        UNITE.borner(unites, erreurs);
        PRIORITE.verifier(priorites, erreurs);
        REGLE.verifier(regles, erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
    }

    /**
     * Filtres saisis (paramètres de la requête) : états par leur nom, unités par leur identifiant ; les valeurs vides sont ignorées.
     *
     * @throws ValidationEchouee nommant chaque champ refusé
     */
    public static FiltresAlertes saisis(Set<String> etats, Set<String> priorites, Set<String> regles, Set<String> unites) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        Set<EtatAlerte> etatsLus = ETAT.lire(etats, FiltresAlertes::etat, erreurs);
        Set<UUID> unitesLues = UNITE.lire(unites, texte -> Optional.of(UUID.fromString(texte)), erreurs);
        try {
            FiltresAlertes filtres = new FiltresAlertes(etatsLus, ChampFiltre.nonVides(priorites), ChampFiltre.nonVides(regles),
                    unitesLues);
            if (erreurs.isEmpty()) {
                return filtres;
            }
        } catch (ValidationEchouee refus) {
            erreurs.addAll(refus.erreurs());
        }
        throw new ValidationEchouee(erreurs);
    }

    /** L'alerte (état, code de priorité, code de règle) répond-elle aux filtres hors unité ? */
    public boolean retient(EtatAlerte etat, String priorite, String regle) {
        return (etats.isEmpty() || etats.contains(etat)) && (priorites.isEmpty() || priorites.contains(priorite))
                && (regles.isEmpty() || regles.contains(regle));
    }

    private static Optional<EtatAlerte> etat(String nom) {
        return Arrays.stream(EtatAlerte.values()).filter(etat -> etat.name().equals(nom)).findFirst();
    }
}
