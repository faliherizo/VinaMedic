package ca.vinaitsolution.vinamedic.decision.domaine.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.SituationCle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Alertes du tenant et leur historique (ajout seul). L'écriture d'une alerte existante est conditionnelle à la version lue
 * (ADR 0040) ; les transitions nouvelles de l'agrégat sont ajoutées à l'historique dans la même transaction.
 */
public interface AlerteRepository {

    /**
     * Verrouille la clé usager × règle jusqu'à la fin de la transaction (ADR 0048), puis lit l'alerte ouverte et le jour de la
     * dernière clôture : deux évaluations simultanées de la même clé se suivent, aucune ne duplique l'autre.
     */
    SituationCle verrouiller(LocataireId locataire, PatientRef patient, RegleId regle);

    void ajouter(Alerte alerte);

    /** Écriture conditionnelle à la version de l'alerte à sa reconstitution ({@code Alerte#versionChargee}). */
    void enregistrer(Alerte alerte);

    Optional<Alerte> parId(LocataireId locataire, AlerteId id);

    /** Alertes reportées dont la date est atteinte ce jour-là, au plus {@code limite}. */
    List<Alerte> reportsEchus(LocataireId locataire, LocalDate jour, int limite);
}
