package ca.vinaitsolution.vinamedic.microbiologie.api.mappeur;

import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntibiogrammeCumuleReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.AntimicrobienCumuleReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.CaseCumuleeReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.OptionsCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.OrganismeCumuleReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.ParametresCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.api.dto.ValeurOptionCumulReponse;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.FichierCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.OptionsCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.ParametresCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CaseCumulee;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.PourcentageSensible;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/** Vues de l'antibiogramme cumulé vers les réponses de l'API (VM-14). */
public final class CumulMappeur {

    private static final Map<String, String> TYPES = Map.of("csv", "text/csv;charset=UTF-8",
            "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private CumulMappeur() {
    }

    public static AntibiogrammeCumuleReponse antibiogramme(AntibiogrammeCumuleVue vue) {
        return new AntibiogrammeCumuleReponse(vue.periode().du(), vue.periode().au(), vue.seuilMinimal(), vue.versionParametres(),
                vue.premiersIsolats(), vue.organismes().stream().map(organisme -> new OrganismeCumuleReponse(organisme.id(),
                        organisme.code().orElse(null), organisme.libelles(), organisme.isolats())).toList(),
                vue.antimicrobiens().stream().map(colonne -> new AntimicrobienCumuleReponse(colonne.code(),
                        colonne.abreviation().orElse(null), colonne.libelles(), colonne.classeAtc().orElse(null))).toList(),
                vue.cases().stream().map(CumulMappeur::cellule).toList());
    }

    private static CaseCumuleeReponse cellule(CaseCumulee cellule) {
        return new CaseCumuleeReponse(cellule.organisme(), cellule.antimicrobien().valeur(), cellule.compte().testes(),
                cellule.compte().sensibles(), cellule.compte().intermediaires(), cellule.compte().resistants(),
                cellule.pourcentage().map(PourcentageSensible::valeur).orElse(null), cellule.estSousSeuil());
    }

    public static OptionsCumulReponse options(OptionsCumulVue vue) {
        return new OptionsCumulReponse(vue.installations().stream()
                .map(installation -> new OptionsCumulReponse.InstallationOptionCumulReponse(installation.id(), installation.nom()))
                .toList(), vue.unites().stream().map(unite -> new OptionsCumulReponse.UniteOptionCumulReponse(unite.id(),
                        unite.installationId(), unite.nom())).toList(), valeurs(vue.typesSpecimen()), valeurs(vue.organismes()),
                vue.antimicrobiens().stream().map(CumulMappeur::antimicrobien).toList(), vue.classesAtc());
    }

    public static ParametresCumulReponse parametres(ParametresCumulVue vue) {
        return new ParametresCumulReponse(vue.seuilMinimal(), vue.specimensDepistage(), vue.version(), valeurs(vue.specimens()));
    }

    public static ResponseEntity<byte[]> fichier(FichierCumulVue fichier) {
        String nom = fichier.nom() + "." + fichier.format();
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(TYPES.get(fichier.format())))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nom, StandardCharsets.UTF_8)
                        .build().toString()).body(fichier.contenu());
    }

    private static AntimicrobienCumuleReponse antimicrobien(AntimicrobienPublieVue antimicrobien) {
        return new AntimicrobienCumuleReponse(antimicrobien.code(), antimicrobien.abreviation(), antimicrobien.libelles(),
                antimicrobien.classeAtc());
    }

    private static List<ValeurOptionCumulReponse> valeurs(List<ValeurCatalogueVue> valeurs) {
        return valeurs.stream().map(valeur -> new ValeurOptionCumulReponse(valeur.id(), valeur.code(), valeur.libelles())).toList();
    }
}
