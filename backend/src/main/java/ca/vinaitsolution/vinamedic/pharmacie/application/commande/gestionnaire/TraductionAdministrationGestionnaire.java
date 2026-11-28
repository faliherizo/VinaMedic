package ca.vinaitsolution.vinamedic.pharmacie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.ReferentielAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationRecueVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.ParametresPharmacie;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.exception.AdministrationRefusee;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.ParametresPharmacieRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.AntimicrobienId;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CatalogueRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.DoseAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.QuantiteAdministree;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.UniteDose;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.VoieAdministration;
import ca.vinaitsolution.vinamedic.referentiel.application.port.DesignationsCatalogues;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Traduit les codes d'une administration reçue dans le référentiel du tenant (VM-04, ADR 0042) par les correspondances en
 * vigueur du système source : médicament par le catalogue désigné pour le rôle {@value #ROLE_MEDICAMENT} (sa valeur cible porte le
 * code d'un antimicrobien), voie et unité par les catalogues désignés dans les paramètres de la pharmacie (VM-01). Aucun code
 * de la source n'a de valeur par défaut.
 */
public class TraductionAdministrationGestionnaire {

    public static final String ROLE_MEDICAMENT = "pharmacie.medicament";

    private final ParametresPharmacieRepository parametres;
    private final Referentiels referentiels;

    public TraductionAdministrationGestionnaire(ParametresPharmacieRepository parametres, Referentiels referentiels) {
        this.parametres = parametres;
        this.referentiels = referentiels;
    }

    /** Ports publiés lus pour traduire : désignations et correspondances (referentiel), antimicrobiens (pharmacie). */
    public record Referentiels(DesignationsCatalogues designations, ValeursCatalogue catalogues,
                               ReferentielAntimicrobiens antimicrobiens) {
    }

    public DoseAdministree traduire(LocataireId locataire, AdministrationRecueVue recue) {
        Origine origine = new Origine(locataire, recue.source().systeme());
        AdministrationRecueVue.Dose dose = recue.dose();
        String codeMolecule = origine.traduire(referentiels.designations().designe(locataire, ROLE_MEDICAMENT)
                .map(CatalogueRef::new), dose.codeMedicament(), AdministrationRefusee::medicamentSansCorrespondance);
        AntimicrobienPublieVue antimicrobien = Optional.of(codeMolecule).filter(CodeAntimicrobien::estValide)
                .flatMap(code -> referentiels.antimicrobiens().parCode(locataire, code))
                .orElseThrow(AdministrationRefusee::antimicrobienInconnu);
        ParametresPharmacie.Designation designation = parametres.charger(locataire).designation();
        String voie = origine.traduire(designation.voies(), dose.codeVoie(), AdministrationRefusee::voieSansCorrespondance);
        String unite = origine.traduire(designation.unites(), dose.codeUnite(), AdministrationRefusee::uniteSansCorrespondance);
        return new DoseAdministree(new AntimicrobienId(antimicrobien.id()), new CodeAntimicrobien(antimicrobien.code()),
                new QuantiteAdministree(dose.quantite()), valide(unite, UniteDose::new, AdministrationRefusee::uniteSansCorrespondance),
                valide(voie, VoieAdministration::new, AdministrationRefusee::voieSansCorrespondance));
    }

    /**
     * Un code cible qui ne forme pas une voie ou une unité (même format de code de valeur) vaut une correspondance absente,
     * jamais une erreur de saisie.
     */
    private static <T> T valide(String code, Function<String, T> fabrique, Supplier<AdministrationRefusee> absente) {
        if (!VoieAdministration.estValide(code)) {
            throw absente.get();
        }
        return fabrique.apply(code);
    }

    /** Le tenant et le système source dont les codes sont traduits. */
    private final class Origine {

        private final LocataireId locataire;
        private final String systemeSource;

        private Origine(LocataireId locataire, String systemeSource) {
            this.locataire = locataire;
            this.systemeSource = systemeSource;
        }

        private String traduire(Optional<CatalogueRef> catalogue, String code, Supplier<AdministrationRefusee> absente) {
            return catalogue.flatMap(designe -> referentiels.catalogues().resoudre(locataire, designe.valeur().toString(),
                    systemeSource, code)).map(ValeurCatalogueVue::code).orElseThrow(absente);
        }
    }
}
