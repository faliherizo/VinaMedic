package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;

import java.util.List;

/** Exporte un rapport ad hoc (EF-06) : le même tableau qu'à l'écran, rendu par la stratégie du format demandé. */
public class ExporterRapportGestionnaire {

    public static final String FORMAT_INCONNU = "rapport.format.inconnu";

    private final ExecuterRapportGestionnaire execution;
    private final List<ExportRapport> formats;
    private final Horloge horloge;

    public ExporterRapportGestionnaire(ExecuterRapportGestionnaire execution, List<ExportRapport> formats, Horloge horloge) {
        this.execution = execution;
        this.formats = List.copyOf(formats);
        this.horloge = horloge;
    }

    @LectureComposeeBornee(borne = "celles du rapport ad hoc : période ≤ 366 jours, ≤ 2 000 lignes (ADR 0055)")
    public FichierRapportVue traiter(ExporterRapportRequete requete) {
        ExportRapport format = formats.stream().filter(candidat -> candidat.format().equals(requete.format())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("format", FORMAT_INCONNU));
        SaisieRapportValidator.Validee validee = SaisieRapportValidator.valider(requete.rapport().saisie());
        TableauRapportVue tableau = execution.produire(requete.rapport(), validee.criteres(), validee.periode());
        PeriodeRapport periode = validee.periode().resoudre(horloge.aujourdhui());
        return format.exporter(tableau, new ExportRapport.Entete(tableau.type(), periode.du() + " — " + periode.au(),
                requete.rapport().langue(), horloge.maintenant()));
    }
}
