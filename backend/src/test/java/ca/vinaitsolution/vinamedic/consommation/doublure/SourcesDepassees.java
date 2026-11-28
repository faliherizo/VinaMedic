package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotPresencesVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.CatalogueDddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.util.List;
import java.util.Set;

/** Sources dont chaque lecture dépasse sa limite : le calcul doit être refusé, jamais tronqué (ADR 0047). */
public final class SourcesDepassees implements AdministrationsAntimicrobiens, PresencesUnites, CatalogueDdd {

    @Override
    public LotAdministrationsVue enVigueur(LocataireId locataire, PeriodeAdministrationsVue periode, Set<String> codes,
                                           int limite) {
        return new LotAdministrationsVue(List.of(), true);
    }

    @Override
    public LotAdministrationsVue duPatient(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode, int limite) {
        return new LotAdministrationsVue(List.of(), true);
    }

    @Override
    public LotPresencesVue presences(LocataireId locataire, Perimetre perimetre, Periode periode, int limite) {
        return new LotPresencesVue(List.of(), true);
    }

    @Override
    public CatalogueDddVue antimicrobiens(LocataireId locataire) {
        return new CatalogueDddVue(List.of(), true);
    }
}
