package ca.vinaitsolution.vinamedic.integration.infrastructure.mllp;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.integration.application.commande.gestionnaire.ReceptionTransportGestionnaire;
import io.micrometer.core.instrument.MeterRegistry;

/** Ce dont les écouteurs ont besoin : la réception par transport, les métriques (SLI), les identifiants de corrélation, l'horloge. */
public record DependancesMllp(ReceptionTransportGestionnaire reception, MeterRegistry mesures, GenerateurIdentifiant generateur,
                              Horloge horloge) {

    /** Horloge et identifiants injectés (ensemble : au plus quatre paramètres par fabrique de bean). */
    public record Outils(Horloge horloge, GenerateurIdentifiant generateur) {
    }
}
