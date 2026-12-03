package ca.vinaitsolution.vinamedic.intervention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.intervention.application.commande.DefinirParametresNotesCommande;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.ParametresNotes;

import java.util.Optional;
import java.util.UUID;

/**
 * Désigne le type d'identifiant imprimé comme NAM (EF-16) ; un identifiant mal formé est refusé sur son champ (400). La stratégie de
 * dépôt du tenant (VM-13c) est conservée.
 */
public class DefinirParametresNotesGestionnaire {

    public static final String TYPE_INVALIDE = "intervention.parametres-notes.type-invalide";

    private final ParametresNotesRepository parametres;

    public DefinirParametresNotesGestionnaire(ParametresNotesRepository parametres) {
        this.parametres = parametres;
    }

    public void traiter(DefinirParametresNotesCommande commande) {
        Optional<UUID> type = commande.typeAssuranceMaladie().map(DefinirParametresNotesGestionnaire::uuid);
        parametres.enregistrer(commande.locataire(), new ParametresNotes(type, parametres.lire(commande.locataire()).depot()));
    }

    private static UUID uuid(String saisi) {
        try {
            return UUID.fromString(saisi);
        } catch (IllegalArgumentException malForme) {
            throw ValidationEchouee.surLeChamp("typeAssuranceMaladie", TYPE_INVALIDE);
        }
    }
}
