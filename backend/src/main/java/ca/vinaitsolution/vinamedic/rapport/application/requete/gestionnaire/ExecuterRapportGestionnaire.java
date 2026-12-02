package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.rapport.application.port.SourceRapport;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.RapportTropVolumineux;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;

/**
 * Rapport ad hoc en temps réel (EF-05, EF-07) : saisie validée, source du type, tableau rendu. Au-delà de 2 000 lignes, le rapport
 * est refusé (422), jamais tronqué.
 */
public class ExecuterRapportGestionnaire {

    private final RegistreSources sources;
    private final Horloge horloge;

    public ExecuterRapportGestionnaire(RegistreSources sources, Horloge horloge) {
        this.sources = sources;
        this.horloge = horloge;
    }

    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 2 000 lignes ; bornes propres de chaque source (ADR 0055)")
    public TableauRapportVue traiter(ExecuterRapportRequete requete) {
        SaisieRapportValidator.Validee validee = SaisieRapportValidator.valider(requete.saisie());
        return produire(requete, validee.criteres(), validee.periode());
    }

    /** Tableau des critères validés sur la période effective du jour. */
    @LectureComposeeBornee(borne = "période ≤ 366 jours ; ≤ 2 000 lignes ; bornes propres de chaque source (ADR 0055)")
    public TableauRapportVue produire(ExecuterRapportRequete requete, CriteresRapport criteres, PeriodeModele periode) {
        SourceRapport source = sources.pour(criteres);
        TableauRapportVue tableau = source.produire(requete.locataire(), new SourceRapport.Execution(criteres,
                periode.resoudre(horloge.aujourdhui()), requete.langue()));
        if (tableau.lignes().size() > TableauRapportVue.LIGNES_MAXIMALES) {
            throw new RapportTropVolumineux();
        }
        return tableau;
    }
}
