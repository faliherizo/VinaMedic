package ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EntetesRapport;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/** Classeur d'un rapport (EF-06) : en-tête en gras et figé, filtre automatique, mesures en nombres (calculables dans Excel). */
@Component
public class ExportXlsxAdaptateur implements ExportRapport {

    private final MessageSource messages;

    public ExportXlsxAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
        return new FichierRapportVue(EntetesRapport.nom(entete, "xlsx"), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                FichierTableur.xlsx(EntetesRapport.table(messages, tableau, entete)));
    }
}
