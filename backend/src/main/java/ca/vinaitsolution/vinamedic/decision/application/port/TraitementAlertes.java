package ca.vinaitsolution.vinamedic.decision.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;

/**
 * Port publié à {@code intervention} (VM-12, ADR 0051) : clore « traitée » l'alerte ouverte d'un usager à laquelle répond une
 * intervention, dans la transaction de l'appelant. Entrées en types neutres ; refus métier propagés (codes stables) : alerte
 * absente, d'un autre tenant ou d'un autre usager (404 {@code decision.alerte.introuvable}), personne sans
 * {@code decision.alertes.traiter} (403 {@code decision.alerte.traitement-interdit}), close (409
 * {@code decision.alerte.etat-incompatible}), version lue dépassée (409 nommant l'auteur, ADR 0040).
 */
public interface TraitementAlertes {

    void traiter(LocataireId locataire, String alerteId, String patientId, Modification modification);
}
