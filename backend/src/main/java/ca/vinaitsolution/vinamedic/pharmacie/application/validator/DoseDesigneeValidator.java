package ca.vinaitsolution.vinamedic.pharmacie.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;

import java.util.Optional;

/**
 * Voie et unité d'une DDD : valeurs en vigueur (non suspendues) des catalogues que le tenant a désignés dans les paramètres de la
 * pharmacie (VM-01, ADR 0041). Sans désignation, la règle « paramètres incomplets » est rapportée sur le champ.
 */
public class DoseDesigneeValidator {

    static final String INCOMPLETS = "pharmacie.parametres.incomplets";
    static final String VOIE_INCONNUE = "pharmacie.ddd.voie-inconnue";
    static final String UNITE_INCONNUE = "pharmacie.ddd.unite-inconnue";

    private final ParametresPharmacieRepository parametres;
    private final ValeursCatalogue catalogues;

    public DoseDesigneeValidator(ParametresPharmacieRepository parametres, ValeursCatalogue catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    /** Ajoute aux erreurs chaque code absent de son catalogue désigné ; un champ déjà invalide (vide) n'est pas revérifié. */
    public void verifier(ErreursValidation erreurs, LocataireId locataire, Optional<VoieAdministration> voie,
                         Optional<UniteDose> unite) {
        ParametresPharmacie.Designation designation = parametres.charger(locataire).designation();
        voie.flatMap(saisie -> refus(locataire, designation.voies(), saisie.code(), VOIE_INCONNUE))
                .ifPresent(code -> erreurs.ajouter("voie", code));
        unite.flatMap(saisie -> refus(locataire, designation.unites(), saisie.code(), UNITE_INCONNUE))
                .ifPresent(code -> erreurs.ajouter("unite", code));
    }

    private Optional<String> refus(LocataireId locataire, Optional<CatalogueRef> catalogue, String code, String inconnu) {
        if (catalogue.isEmpty()) {
            return Optional.of(INCOMPLETS);
        }
        boolean estProposee = catalogues.valeurs(locataire, catalogue.get().valeur().toString()).stream()
                .anyMatch(valeur -> valeur.estEnVigueur() && valeur.code().equals(code));
        return estProposee ? Optional.empty() : Optional.of(inconnu);
    }
}
