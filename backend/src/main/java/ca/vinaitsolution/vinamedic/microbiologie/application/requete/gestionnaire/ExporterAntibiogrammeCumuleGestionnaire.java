package ca.vinaitsolution.vinamedic.microbiologie.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.microbiologie.application.mappeur.PerimetreCumulMappeur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.CalculerAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.ExporterAntibiogrammeCumuleRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.requete.LireOptionsCumulRequete;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.FichierCumulVue;

import java.util.List;

/**
 * Export de l'antibiogramme cumulé (EF-06) : même calcul que l'écran, au format demandé ; nom de fichier tiré de la période seule
 * ({@code antibiogramme-cumule-2026-01-01-2026-06-30}), sans renseignement personnel. Le fichier rappelle le périmètre demandé,
 * nommé par les valeurs proposées aux filtres, le seuil et la version des paramètres appliqués (VM-14b).
 */
public class ExporterAntibiogrammeCumuleGestionnaire {

    static final String FORMAT_INVALIDE = "microbiologie.cumul.format-invalide";

    private final CalculerAntibiogrammeCumuleGestionnaire calcul;
    private final LireOptionsCumulGestionnaire options;
    private final List<ExportAntibiogrammeCumule> formats;

    public ExporterAntibiogrammeCumuleGestionnaire(CalculerAntibiogrammeCumuleGestionnaire calcul, LireOptionsCumulGestionnaire options,
                                                   List<ExportAntibiogrammeCumule> formats) {
        this.calcul = calcul;
        this.options = options;
        this.formats = List.copyOf(formats);
    }

    @ReferentielBorne
    public FichierCumulVue traiter(ExporterAntibiogrammeCumuleRequete requete) {
        ExportAntibiogrammeCumule export = formats.stream()
                .filter(format -> requete.format().filter(format.format()::equals).isPresent()).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("format", FORMAT_INVALIDE));
        AntibiogrammeCumuleVue antibiogramme = calcul.traiter(new CalculerAntibiogrammeCumuleRequete(requete.locataire(),
                requete.filtres()));
        return new FichierCumulVue("antibiogramme-cumule-" + antibiogramme.periode().du() + "-" + antibiogramme.periode().au(),
                export.format(), export.produire(antibiogramme, PerimetreCumulMappeur.perimetre(requete.filtres(),
                options.traiter(new LireOptionsCumulRequete(requete.locataire())))));
    }
}
