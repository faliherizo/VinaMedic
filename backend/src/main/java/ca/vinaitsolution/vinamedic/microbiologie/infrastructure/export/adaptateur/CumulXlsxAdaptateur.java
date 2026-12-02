package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import org.springframework.stereotype.Component;

/**
 * Export XLSX de l'antibiogramme cumulé (Apache POI, déjà employé par MT-10 c) : une feuille, filtre automatique sur la ligne
 * d'en-têtes et volet figé (EF-06 : « s'ouvre dans Excel avec filtres ») ; comptes et % S en cellules numériques, aucune formule.
 */
@Component
public class CumulXlsxAdaptateur implements ExportAntibiogrammeCumule {

    private final TableCumulAdaptateur table;

    public CumulXlsxAdaptateur(TableCumulAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public byte[] produire(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre) {
        return FichierTableur.xlsx(table.table(antibiogramme, perimetre));
    }
}
