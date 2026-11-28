package ca.vinaitsolution.vinamedic.consommation.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FiltresConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.PeriodeConsommation;

import java.util.Optional;
import java.util.Set;

/** Critères neutres → demande du domaine ; toutes les erreurs (période, filtres, axes) rapportées en une fois, champ par champ. */
public final class CriteresConsommationValidator {

    private CriteresConsommationValidator() {
    }

    public static DemandeConsommation demande(CriteresConsommationVue criteres) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<PeriodeConsommation> periode = erreurs.champ(() -> new PeriodeConsommation(criteres.du(), criteres.au()));
        Optional<FiltresConsommation> filtres = erreurs.champ(() -> new FiltresConsommation(criteres.installations(),
                criteres.unites(), criteres.molecules(), criteres.classesAtc(), criteres.voies()));
        Optional<Set<AxeRegroupement>> axes = erreurs.champ(() -> AxeRegroupement.lire(criteres.axes()));
        erreurs.verifier();
        return new DemandeConsommation(periode.orElseThrow(), filtres.orElseThrow(), axes.orElseThrow());
    }
}
