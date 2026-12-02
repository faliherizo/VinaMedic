package ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EntetesRapport;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/**
 * CSV d'un rapport (EF-06) : UTF-8 avec marque d'ordre (Excel), séparateur « ; », guillemets doublés ; une cellule qui commencerait
 * par =, +, -, @ est préfixée d'une apostrophe (injection de formule, OWASP).
 */
@Component
public class ExportCsvAdaptateur implements ExportRapport {

    private final MessageSource messages;

    public ExportCsvAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
        return new FichierRapportVue(EntetesRapport.nom(entete, "csv"), "text/csv;charset=UTF-8",
                FichierTableur.csv(EntetesRapport.table(messages, tableau, entete)));
    }
}
