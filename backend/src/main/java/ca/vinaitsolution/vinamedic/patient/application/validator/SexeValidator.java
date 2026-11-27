package ca.vinaitsolution.vinamedic.patient.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.commande.CreerPatientCommande;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.SexeRef;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Optional;
import java.util.UUID;

/**
 * Sexe d'un patient créé (ST-13 bis, règles 1 à 3) : une valeur choisie doit être en vigueur dans le catalogue désigné ; un code
 * transmis est traduit par la correspondance du système source, sans valeur par défaut ; sans catalogue désigné, un code transmis est
 * ignoré et une valeur choisie refusée.
 */
public class SexeValidator {

    /** Rôle du catalogue des sexes, désigné par le tenant dans le référentiel (ST-13 bis). */
    public static final String ROLE_SEXE = "patient.sexe";
    static final String CHAMP = "sexe";
    static final String SEXE_INCONNU = "patient.sexe-inconnu";
    static final String SANS_CORRESPONDANCE = "patient.sexe-sans-correspondance";

    private final DesignationsCatalogues designations;
    private final ValeursCatalogue catalogues;

    public SexeValidator(DesignationsCatalogues designations, ValeursCatalogue catalogues) {
        this.designations = designations;
        this.catalogues = catalogues;
    }

    public Optional<SexeRef> valider(LocataireId locataire, Optional<CreerPatientCommande.Sexe> sexe, ErreursValidation erreurs) {
        if (sexe.isEmpty()) {
            return Optional.empty();
        }
        Optional<UUID> catalogue = designations.designe(locataire, ROLE_SEXE);
        return switch (sexe.get()) {
            case CreerPatientCommande.Choisi choisi -> choisi(locataire, catalogue, choisi.valeur(), erreurs);
            case CreerPatientCommande.Transmis transmis -> catalogue.flatMap(designe -> transmis(locataire, designe, transmis, erreurs));
        };
    }

    private Optional<SexeRef> choisi(LocataireId locataire, Optional<UUID> catalogue, UUID valeur, ErreursValidation erreurs) {
        boolean enVigueur = catalogue.map(designe -> catalogues.valeurs(locataire, designe.toString()).stream()
                .anyMatch(candidate -> candidate.id().equals(valeur) && candidate.estEnVigueur())).orElse(false);
        if (!enVigueur) {
            erreurs.ajouter(CHAMP, SEXE_INCONNU);
            return Optional.empty();
        }
        return Optional.of(new SexeRef(valeur));
    }

    private Optional<SexeRef> transmis(LocataireId locataire, UUID catalogue, CreerPatientCommande.Transmis transmis,
                                       ErreursValidation erreurs) {
        Optional<SexeRef> traduit = catalogues.resoudre(locataire, catalogue.toString(), transmis.systemeSource(), transmis.code())
                .map(ValeurCatalogueVue::id).map(SexeRef::new);
        if (traduit.isEmpty()) {
            erreurs.ajouter(CHAMP, SANS_CORRESPONDANCE);
        }
        return traduit;
    }
}
