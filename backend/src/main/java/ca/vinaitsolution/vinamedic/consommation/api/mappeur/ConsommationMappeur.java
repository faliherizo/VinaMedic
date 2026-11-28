package ca.vinaitsolution.vinamedic.consommation.api.mappeur;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.consommation.api.dto.AntibiotiquesInfectionReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.ConversionUniteReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.DimensionsConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.FenetreAntibiotiquesReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.IndicateursConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.InstallationDimensionReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.LieuConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.LigneConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.MoleculeConsommationReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.MoleculeFenetreReponse;
import ca.vinaitsolution.vinamedic.consommation.api.dto.NonCalculableReponse;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.DimensionsConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreAntibiotiquesVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.IndicateursConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeFenetreVue;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Vues de la consommation → réponses de l'API ; un champ facultatif vide est rendu {@code null}. */
public final class ConsommationMappeur {

    static final String LIEU_INVALIDE = "consommation.filtre.lieu-invalide";

    private ConsommationMappeur() {
    }

    /** Identifiants de lieux reçus (installation, unité) : un identifiant illisible est refusé sur le champ nommé. */
    public static Set<UUID> identifiants(ErreursValidation erreurs, String champ, List<String> valeurs) {
        Set<UUID> identifiants = new HashSet<>();
        for (String valeur : Optional.ofNullable(valeurs).orElse(List.of())) {
            try {
                identifiants.add(UUID.fromString(valeur));
            } catch (IllegalArgumentException illisible) {
                erreurs.ajouter(champ, LIEU_INVALIDE);
                return Set.of();
            }
        }
        return identifiants;
    }

    /** Lignes calculées (toutes) rendues par page : la pagination de l'écran s'applique au résultat, jamais au calcul. */
    public static ConsommationReponse consommation(ConsommationVue vue, Pagination pagination) {
        List<LigneConsommationVue> lignes = vue.lignes();
        int debut = Math.min(pagination.decalage(), lignes.size());
        Page<LigneConsommationVue> page = new Page<>(lignes.subList(debut, Math.min(debut + pagination.taille(), lignes.size())),
                pagination.page(), pagination.taille(), lignes.size());
        return new ConsommationReponse(vue.du(), vue.au(), vue.axes(), vue.joursPresence(), indicateurs(vue.total()),
                new PageReponse<>(page.elements().stream().map(ConsommationMappeur::ligne).toList(), page.page(), page.taille(),
                        page.total(), page.totalPages()),
                vue.nonCalculables().stream().map(non -> new NonCalculableReponse(non.motif(), non.administrations(),
                        non.molecules())).toList());
    }

    public static DimensionsConsommationReponse dimensions(DimensionsConsommationVue vue) {
        return new DimensionsConsommationReponse(vue.installations().stream().map(installation ->
                new InstallationDimensionReponse(installation.id(), installation.code(), installation.nom(),
                        installation.unites().stream().map(ConsommationMappeur::lieu).toList())).toList(),
                vue.molecules().stream().map(ConsommationMappeur::molecule).toList(), vue.classesAtc(), vue.voies());
    }

    public static AntibiotiquesInfectionReponse antibiotiques(AntibiotiquesInfectionVue vue) {
        return new AntibiotiquesInfectionReponse(vue.episodeLe(), vue.joursAvant(), vue.joursPendant(), fenetre(vue.avant()),
                fenetre(vue.pendant()));
    }

    public static PageReponse<ConversionUniteReponse> conversions(Page<ConversionUniteVue> page) {
        return new PageReponse<>(page.elements().stream().map(conversion -> new ConversionUniteReponse(conversion.id(),
                conversion.uniteSource(), conversion.uniteCible(), conversion.facteur())).toList(), page.page(), page.taille(),
                page.total(), page.totalPages());
    }

    private static LigneConsommationReponse ligne(LigneConsommationVue ligne) {
        return new LigneConsommationReponse(ligne.installation().map(ConsommationMappeur::lieu).orElse(null),
                ligne.unite().map(ConsommationMappeur::lieu).orElse(null), ligne.molecule().map(ConsommationMappeur::molecule)
                .orElse(null), ligne.classeAtc().orElse(null), ligne.voie().orElse(null), ligne.joursPresence(),
                indicateurs(ligne.indicateurs()));
    }

    private static IndicateursConsommationReponse indicateurs(IndicateursConsommationVue vue) {
        return new IndicateursConsommationReponse(vue.ddd(), vue.dot(), vue.lot(), vue.dddPour1000().orElse(null),
                vue.dotPour1000().orElse(null), vue.lotPour1000().orElse(null), vue.administrations(),
                vue.administrationsSansDdd());
    }

    private static LieuConsommationReponse lieu(LieuConsommationVue lieu) {
        return new LieuConsommationReponse(lieu.id(), lieu.code().orElse(null), lieu.nom().orElse(null));
    }

    private static MoleculeConsommationReponse molecule(MoleculeConsommationVue molecule) {
        return new MoleculeConsommationReponse(molecule.code(), molecule.abreviation().orElse(null), molecule.libelles(),
                molecule.classeAtc().orElse(null));
    }

    private static FenetreAntibiotiquesReponse fenetre(FenetreAntibiotiquesVue fenetre) {
        return new FenetreAntibiotiquesReponse(fenetre.du(), fenetre.au(), fenetre.lot(),
                fenetre.molecules().stream().map(ConsommationMappeur::molecule).toList());
    }

    private static MoleculeFenetreReponse molecule(MoleculeFenetreVue molecule) {
        return new MoleculeFenetreReponse(molecule(molecule.molecule()), molecule.jours(), molecule.administrations(),
                molecule.ddd().orElse(null), molecule.administrationsSansDdd(), molecule.premierJour(), molecule.dernierJour(),
                molecule.voies());
    }
}
