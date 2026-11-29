package ca.vinaitsolution.vinamedic.intervention.application.validator;

import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.commande.ConsignerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.CorrigerInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.SuivreInterventionCommande;
import ca.vinaitsolution.vinamedic.intervention.application.port.CataloguesIntervention;
import ca.vinaitsolution.vinamedic.intervention.application.vue.ValeurInterventionVue;
import ca.vinaitsolution.vinamedic.intervention.domaine.exception.CataloguesNonDesignes;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.CodeValeur;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Correction;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Saisie;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Suivi;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Texte;
import ca.vinaitsolution.vinamedic.patient.application.port.RepertoirePatients;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Valide une saisie d'intervention et rapporte toutes ses erreurs en une fois : usager du tenant, codes de type et de résultat
 * en vigueur dans les catalogues désignés (ADR 0005), textes bornés. Sans catalogues désignés : 422.
 */
public class SaisieInterventionValidator {

    public static final String PATIENT_INCONNU = "intervention.patient.inconnu";

    private final CataloguesIntervention catalogues;
    private final RepertoirePatients patients;

    public SaisieInterventionValidator(CataloguesIntervention catalogues, RepertoirePatients patients) {
        this.catalogues = catalogues;
        this.patients = patients;
    }

    public Saisie consignation(LocataireId locataire, ConsignerInterventionCommande.Demande demande) {
        Codes codes = codes(locataire);
        ErreursValidation erreurs = new ErreursValidation();
        if (demande.patientId() == null || !patients.existe(locataire, demande.patientId().toString())) {
            erreurs.ajouter("patientId", PATIENT_INCONNU);
        }
        Optional<CodeValeur> type = erreurs.champ(() -> codes.type(demande.type()));
        Optional<Texte> recommandation = erreurs.champ(() -> Texte.recommandation(demande.recommandation()));
        Optional<Optional<CodeValeur>> resultat = erreurs.champ(() -> demande.resultat().map(codes::resultat));
        erreurs.verifier();
        return new Saisie(type.orElseThrow(), recommandation.orElseThrow(), resultat.orElseThrow());
    }

    public Suivi suivi(LocataireId locataire, SuivreInterventionCommande.Demande demande) {
        Codes codes = codes(locataire);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Texte> commentaire = erreurs.champ(() -> Texte.commentaire(demande.commentaire()));
        Optional<Optional<CodeValeur>> resultat = erreurs.champ(() -> demande.resultat().map(codes::resultat));
        if (demande.date() == null) {
            erreurs.ajouter("date", Suivi.DATE_INVALIDE);
        }
        erreurs.verifier();
        return new Suivi(demande.date(), commentaire.orElseThrow(), resultat.orElseThrow());
    }

    public Correction correction(LocataireId locataire, CorrigerInterventionCommande.Demande demande) {
        Codes codes = codes(locataire);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Texte> motif = erreurs.champ(() -> Texte.motif(demande.motif()));
        Optional<Optional<CodeValeur>> type = erreurs.champ(() -> demande.type().map(codes::type));
        Optional<Optional<CodeValeur>> resultat = erreurs.champ(() -> demande.resultat().map(codes::resultat));
        Optional<Optional<Texte>> recommandation = erreurs.champ(() -> demande.recommandation().map(Texte::recommandation));
        erreurs.verifier();
        return new Correction(motif.orElseThrow(), type.orElseThrow(), resultat.orElseThrow(), recommandation.orElseThrow());
    }

    private Codes codes(LocataireId locataire) {
        if (!catalogues.sontDesignes(locataire)) {
            throw new CataloguesNonDesignes();
        }
        return new Codes(enVigueur(catalogues.types(locataire)), enVigueur(catalogues.resultats(locataire)));
    }

    private static Set<String> enVigueur(List<ValeurInterventionVue> valeurs) {
        return valeurs.stream().filter(ValeurInterventionVue::estEnVigueur).map(ValeurInterventionVue::code).collect(Collectors.toSet());
    }

    /** Codes en vigueur des deux catalogues : un code absent est inconnu, nommé sur son champ. */
    private record Codes(Set<String> types, Set<String> resultats) {

        CodeValeur type(String saisi) {
            return connu(CodeValeur.type(saisi), types, CodeValeur.TYPE, CodeValeur.TYPE_INCONNU);
        }

        CodeValeur resultat(String saisi) {
            return connu(CodeValeur.resultat(saisi), resultats, CodeValeur.RESULTAT, CodeValeur.RESULTAT_INCONNU);
        }

        private static CodeValeur connu(CodeValeur code, Set<String> admis, String champ, String erreur) {
            if (!admis.contains(code.code())) {
                throw ValidationEchouee.surLeChamp(champ, erreur);
            }
            return code;
        }
    }
}
