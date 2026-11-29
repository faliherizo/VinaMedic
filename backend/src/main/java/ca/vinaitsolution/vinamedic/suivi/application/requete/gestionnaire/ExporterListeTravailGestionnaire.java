package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.suivi.application.port.ExportListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.requete.ExporterListeTravailRequete;
import ca.vinaitsolution.vinamedic.suivi.application.service.CompositionUsagersListe;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.ResponsablesSuivi;
import ca.vinaitsolution.vinamedic.suivi.application.vue.FichierListeVue;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.ListeTravail;

import java.util.List;
import java.util.Objects;

/**
 * Export de la liste (EF-17 « exporter vers Excel ») : tous les usagers composés, même tri et même filtre que la page, au format
 * demandé ; nom de fichier {@code liste-de-travail-<identifiant>}, sans renseignement personnel. Format inconnu : 400 sur
 * {@code format}.
 */
public class ExporterListeTravailGestionnaire {

    static final String FORMAT_INCONNU = "commun.validation.format-invalide";

    private final PorteeListes portee;
    private final CompositionUsagersListe composition;
    private final ResponsablesSuivi responsables;
    private final List<ExportListeTravail> formats;

    public ExporterListeTravailGestionnaire(PorteeListes portee, CompositionUsagersListe composition, ResponsablesSuivi responsables,
                                            List<ExportListeTravail> formats) {
        this.portee = portee;
        this.composition = composition;
        this.responsables = responsables;
        this.formats = List.copyOf(formats);
    }

    @LectureComposeeBornee(borne = "≤ 500 membres de la portée et ≤ 500 entrées de la liste ; dépassement refusé (422), jamais tronqué")
    public FichierListeVue traiter(ExporterListeTravailRequete requete) {
        ExportListeTravail export = formats.stream().filter(candidat -> candidat.format().equals(requete.format())).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("format", FORMAT_INCONNU));
        ListeTravail liste = portee.visible(requete.locataire(), requete.liste());
        List<UsagerListeVue> usagers = responsables.completer(requete.locataire(),
                composition.composer(requete.locataire(), liste, requete.criteres()));
        return new FichierListeVue("liste-de-travail-" + liste.id().valeur(), export.format(),
                Objects.requireNonNull(export.produire(liste.nom().valeur(), usagers)));
    }
}
