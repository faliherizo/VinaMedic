package ca.vinaitsolution.vinamedic.identite.application.port;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.vue.PersonneAnnuaireVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.ParametresAnnuaire;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;

import java.util.Optional;

/**
 * Liaison LDAPS à l'annuaire de l'organisme (DV-4.3, ADR 0045) : recherche de la personne par le compte de service, liaison avec ses
 * propres identifiants, lecture de ses groupes. Liaisons simultanées bornées.
 */
public interface AuthentificationAnnuaire {

    /**
     * La personne et ses groupes si l'annuaire accepte ce mot de passe ; rien s'il le refuse, si l'identifiant est inconnu ou ambigu.
     *
     * @throws ca.vinaitsolution.vinamedic.identite.domaine.exception.AnnuaireIndisponible annuaire injoignable, certificat refusé,
     *                                                                                     secret absent ou compte de service refusé
     * @throws ca.vinaitsolution.vinamedic.commun.domaine.exception.CapaciteDepassee       liaisons simultanées épuisées
     */
    Optional<PersonneAnnuaireVue> authentifier(LocataireId locataire, ParametresAnnuaire.Configuration configuration,
                                               SujetUtilisateur identifiant, MotDePasse motDePasse);
}
