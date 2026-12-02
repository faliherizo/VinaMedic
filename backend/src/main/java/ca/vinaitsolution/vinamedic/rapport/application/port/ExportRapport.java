package ca.vinaitsolution.vinamedic.rapport.application.port;

import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;

/** Rendu d'un tableau de rapport dans un format (EF-06) : une stratégie par format. */
public interface ExportRapport {

    String format();

    FichierRapportVue exporter(TableauRapportVue tableau, Entete entete);

    /** Titre du rapport, période, langue des libellés et instant de production, pour l'en-tête du fichier. */
    record Entete(String titre, String periode, String langue, java.time.Instant produitLe) {
    }
}
