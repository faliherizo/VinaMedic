package ca.vinaitsolution.vinamedic.intervention.infrastructure.planification.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.journal.ContexteJournal;
import ca.vinaitsolution.vinamedic.locataire.application.port.RepertoireLocatairesActifs;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DeposerNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire.DeposerNotesGestionnaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.UUID;

/**
 * Envoi périodique des dépôts HL7 (VM-13c, ADR 0060) : un lot par tenant actif, chacun dans sa transaction (dépôts verrouillés pour ce
 * passage) ; un tenant en échec est journalisé (sans donnée) et n'empêche pas de servir les suivants.
 */
public class DepotsPlanifiesAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(DepotsPlanifiesAdaptateur.class);

    private final RepertoireLocatairesActifs locataires;
    private final DeposerNotesGestionnaire depot;
    private final TransactionTemplate transaction;

    public DepotsPlanifiesAdaptateur(RepertoireLocatairesActifs locataires, DeposerNotesGestionnaire depot, TransactionTemplate transaction) {
        this.locataires = locataires;
        this.depot = depot;
        this.transaction = transaction;
    }

    public void deposer() {
        try (ContexteJournal.Portee portee = ContexteJournal.passage("intervention.depots")) {
            Page<String> page = locataires.actifs(new Pagination(1, Pagination.TAILLE_MAXIMALE));
            page.elements().forEach(this::servir);
            for (int numero = 2; numero <= page.totalPages(); numero++) {
                locataires.actifs(new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements().forEach(this::servir);
            }
        }
    }

    /** Le tenant servi reste dans le contexte du journal jusqu'à la fin, erreur comprise (les ressources ferment avant un catch). */
    private void servir(String locataire) {
        try (ContexteJournal.Portee portee = ContexteJournal.locataire(locataire)) {
            servirSansInterrompre(locataire);
        }
    }

    private void servirSansInterrompre(String locataire) {
        try {
            transaction.executeWithoutResult(etat -> depot.traiter(new DeposerNotesCommande(new LocataireId(UUID.fromString(locataire)))));
        } catch (DataAccessException indisponible) {
            JOURNAL.warn("Dépôts interrompus pour ce tenant : {}", indisponible.getClass().getSimpleName());
        } catch (RuntimeException imprevue) {
            JOURNAL.error("Dépôts en échec pour ce tenant", imprevue);
        }
    }
}
