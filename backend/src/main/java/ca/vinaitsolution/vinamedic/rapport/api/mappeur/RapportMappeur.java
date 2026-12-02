package ca.vinaitsolution.vinamedic.rapport.api.mappeur;

import ca.vinaitsolution.vinamedic.rapport.api.dto.ExecutionRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ModeleRapportDemande;
import ca.vinaitsolution.vinamedic.rapport.api.dto.ModeleRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.api.dto.TableauRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.api.dto.TypeRapportReponse;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TypeRapportVue;

import java.util.Optional;

/** Demandes et réponses d'API des rapports. */
public final class RapportMappeur {

    private RapportMappeur() {
    }

    public static SaisieRapportValidator.Saisie saisie(ExecutionRapportDemande demande) {
        return new SaisieRapportValidator.Saisie(demande.type(), demande.filtres(), facultatif(demande.regroupement()),
                Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()), Optional.ofNullable(demande.joursGlissants()));
    }

    public static SaisieRapportValidator.Saisie saisie(ModeleRapportDemande demande) {
        return new SaisieRapportValidator.Saisie(demande.type(), demande.filtres(), facultatif(demande.regroupement()),
                Optional.ofNullable(demande.du()), Optional.ofNullable(demande.au()), Optional.ofNullable(demande.joursGlissants()));
    }

    public static TypeRapportReponse type(TypeRapportVue vue) {
        return new TypeRapportReponse(vue.type(), vue.filtres(), vue.regroupements());
    }

    public static ModeleRapportReponse modele(ModeleRapportVue vue) {
        return new ModeleRapportReponse(vue.id(), vue.code(), vue.libelles(), vue.type(), vue.filtres(), vue.regroupement().orElse(null),
                vue.periode().du().orElse(null), vue.periode().au().orElse(null), vue.periode().joursGlissants().orElse(null), vue.version());
    }

    public static TableauRapportReponse tableau(TableauRapportVue vue) {
        return new TableauRapportReponse(vue.type(), vue.colonnes().stream().map(colonne -> new TableauRapportReponse.ColonneRapportReponse(
                colonne.code(), colonne.nature().name())).toList(), vue.lignes(), vue.syntheses().stream()
                .map(synthese -> new TableauRapportReponse.SyntheseRapportReponse(synthese.code(), synthese.valeur().orElse(null),
                        synthese.points())).toList());
    }

    private static Optional<String> facultatif(String valeur) {
        return Optional.ofNullable(valeur).filter(texte -> !texte.isBlank());
    }
}
