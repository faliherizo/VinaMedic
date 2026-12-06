package ca.vinaitsolution.vinamedic.consommation.application.mappeur;

import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Medecin;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DddDatee;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Dose;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Lieu;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Molecule;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Presence;
import ca.vinaitsolution.vinamedic.parcours.application.vue.PresenceUniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPopulationVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Vues publiées par {@code pharmacie} et {@code parcours} → valeurs du calcul (aucun type d'un autre module n'entre au domaine). */
public final class SourcesMappeur {

    private SourcesMappeur() {
    }

    public static Map<String, Molecule> molecules(List<AntimicrobienDddVue> catalogue) {
        return catalogue.stream().map(SourcesMappeur::molecule).collect(Collectors.toMap(Molecule::code, Function.identity()));
    }

    public static Molecule molecule(AntimicrobienDddVue antimicrobien) {
        return new Molecule(antimicrobien.code(), Optional.ofNullable(antimicrobien.codeAtc()),
                Optional.ofNullable(antimicrobien.classeAtc()), antimicrobien.ddd().stream()
                .map(ddd -> new DddDatee(ddd.voie(), ddd.quantite(), ddd.unite(), ddd.effetDu())).toList());
    }

    public static Dose dose(AdministrationPopulationVue administration) {
        return new Dose(administration.patientId(), administration.sejourId(), new Dose.Produit(administration.antimicrobienCode(),
                administration.voie(), administration.quantite(), administration.unite()), administration.administreeLe(),
                administration.prescripteur().map(prescripteur -> new Medecin(prescripteur.identifiant(), prescripteur.nom())));
    }

    public static Presence presence(PresenceUniteVue presence) {
        return new Presence(presence.sejourId(), presence.patientId(), new Lieu(presence.installationId(), presence.uniteId()),
                presence.debut(), Optional.of(presence.fin()));
    }
}
