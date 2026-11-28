package ca.vinaitsolution.vinamedic.pharmacie.application.port;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AdministrationPublieeVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;

/**
 * Port publié de lecture des administrations (VM-04), pour {@code consommation} (VM-07) et {@code suivi} (VM-08) : seules les
 * administrations <em>en vigueur</em> comptent (une annulée ou remplacée n'est jamais additionnée). Jours inclus ; un usager mal
 * formé vaut « aucun » (page vide) : le port ne renvoie jamais d'erreur de saisie au module appelant.
 */
public interface AdministrationsPatient {

    /** Administrations en vigueur de l'usager (UUID textuel), de la plus ancienne à la plus récente. */
    Page<AdministrationPublieeVue> enVigueur(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                             Pagination pagination);

    /** Agrégat jour × molécule × voie × unité, trié dans cet ordre. */
    Page<ConsommationJourVue> parJour(LocataireId locataire, String patientId, PeriodeAdministrationsVue periode,
                                      Pagination pagination);
}
