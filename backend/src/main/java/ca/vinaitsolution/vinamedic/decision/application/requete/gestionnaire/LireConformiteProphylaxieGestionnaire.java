package ca.vinaitsolution.vinamedic.decision.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.decision.application.requete.LireConformiteProphylaxieRequete;
import ca.vinaitsolution.vinamedic.decision.application.service.CalculConformiteProphylaxie;
import ca.vinaitsolution.vinamedic.decision.application.vue.ConformiteProphylaxieVue;
import ca.vinaitsolution.vinamedic.decision.application.vue.LotCasChirurgicauxVue;
import ca.vinaitsolution.vinamedic.decision.domaine.exception.VolumeProphylaxieDepasse;

import java.time.temporal.ChronoUnit;

/**
 * Conformité de l'antibioprophylaxie d'une période (EF-28, DV-2.27 ; ADR 0051), calculée à la lecture par
 * {@link CalculConformiteProphylaxie}. Au-delà de {@value #CHIRURGIES_MAXIMUM} chirurgies, la lecture est refusée, jamais tronquée.
 */
public class LireConformiteProphylaxieGestionnaire {

    public static final int PERIODE_MAXIMALE_JOURS = 92;
    public static final int CHIRURGIES_MAXIMUM = 500;
    public static final String REQUIS = "commun.validation.requis";

    private final CalculConformiteProphylaxie.Sources sources;
    private final Horloge horloge;

    public LireConformiteProphylaxieGestionnaire(CalculConformiteProphylaxie.Sources sources, Horloge horloge) {
        this.sources = sources;
        this.horloge = horloge;
    }

    @LectureComposeeBornee(borne = "période ≤ 92 jours ; ≤ 500 chirurgies (422 au-delà) ; ≤ 200 règles ; un contexte clinique "
            + "borné (ADR 0048) par usager et jour")
    public ConformiteProphylaxieVue traiter(LireConformiteProphylaxieRequete requete) {
        verifierPeriode(requete);
        LotCasChirurgicauxVue lot = sources.actes().dansLaPeriode(requete.locataire(), requete.du(), requete.au(),
                CHIRURGIES_MAXIMUM);
        if (lot.depasse()) {
            throw new VolumeProphylaxieDepasse();
        }
        return new ConformiteProphylaxieVue(requete.du(), requete.au(), lot.elements().size(),
                CalculConformiteProphylaxie.calculer(sources, requete.locataire(), horloge.aujourdhui(), lot));
    }

    private static void verifierPeriode(LireConformiteProphylaxieRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        if (requete.du() == null) {
            erreurs.ajouter("du", REQUIS);
        }
        if (requete.au() == null) {
            erreurs.ajouter("au", REQUIS);
        }
        erreurs.verifier();
        long jours = ChronoUnit.DAYS.between(requete.du(), requete.au());
        if (jours < 0 || jours >= PERIODE_MAXIMALE_JOURS) {
            erreurs.ajouter("au", ListerChirurgiesGestionnaire.PERIODE_INVALIDE);
        }
        erreurs.verifier();
    }
}
