package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.LotAdministrationsVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

import java.util.Set;

/**
 * Port publié à {@code consommation} (VM-07, ADR 0047) : administrations <em>en vigueur</em> d'une population ou d'un usager sur
 * une période (jours inclus), dans l'ordre chronologique, bornées à {@code limite} lignes. Au-delà, le lot est marqué
 * {@code depasse} : l'appelant refuse le calcul, jamais un résultat tronqué. Un usager ou un code mal formé vaut « aucun ».
 */
public interface AdministrationsAntimicrobiens {

    /** Administrations en vigueur du tenant sur la période, restreintes à ces codes d'antimicrobien (vide : tous les codes). */
    LotAdministrationsVue enVigueur(LocataireId locataire, PeriodeAdministrationsVue periode, Set<String> codes, int limite);

    /** Administrations en vigueur de l'usager (UUID textuel) sur la période. */
    LotAdministrationsVue duPatient(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode, int limite);
}
