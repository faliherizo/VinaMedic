package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.PerimetreCumulVue;
import org.springframework.stereotype.Component;

/**
 * Export CSV de l'antibiogramme cumulé (EF-06) : UTF-8 avec marque (Excel reconnaît l'encodage), point-virgule ; toute cellule
 * commençant par = + - @, tabulation ou retour chariot est neutralisée (injection de formule).
 */
@Component
public class CumulCsvAdaptateur implements ExportAntibiogrammeCumule {

    private final TableCumulAdaptateur table;

    public CumulCsvAdaptateur(TableCumulAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public byte[] produire(AntibiogrammeCumuleVue antibiogramme, PerimetreCumulVue perimetre) {
        return FichierTableur.csv(table.table(antibiogramme, perimetre));
    }
}
