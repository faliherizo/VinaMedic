package ca.vinaitsolution.vinamedic.consommation.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Critères neutres → demande du domaine ; toutes les erreurs (période, lieux, filtres, axes) rapportées en une fois, champ par
 * champ. Un identifiant de lieu illisible est refusé sur son champ ({@code installation}, {@code unite}).
 */
public final class CriteresConsommationValidator {

    static final String LIEU_INVALIDE = "consommation.filtre.lieu-invalide";

    private CriteresConsommationValidator() {
    }

    public static DemandeConsommation demande(CriteresConsommationVue criteres) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<PeriodeConsommation> periode = erreurs.champ(() -> new PeriodeConsommation(criteres.du(), criteres.au()));
        Set<UUID> installations = identifiants(erreurs, "installation", criteres.installations());
        Set<UUID> unites = identifiants(erreurs, "unite", criteres.unites());
        Optional<FiltresConsommation> filtres = erreurs.champ(() -> new FiltresConsommation(installations, unites,
                criteres.molecules(), criteres.classesAtc(), criteres.voies(), criteres.medecins()));
        Optional<Set<AxeRegroupement>> axes = erreurs.champ(() -> AxeRegroupement.lire(criteres.axes()));
        erreurs.verifier();
        return new DemandeConsommation(periode.orElseThrow(), filtres.orElseThrow(), axes.orElseThrow());
    }

    private static Set<UUID> identifiants(ErreursValidation erreurs, String champ, Set<String> valeurs) {
        Set<UUID> identifiants = new HashSet<>();
        for (String valeur : valeurs) {
            try {
                identifiants.add(UUID.fromString(valeur));
            } catch (IllegalArgumentException illisible) {
                erreurs.ajouter(champ, LIEU_INVALIDE);
                return Set.of();
            }
        }
        return identifiants;
    }
}
