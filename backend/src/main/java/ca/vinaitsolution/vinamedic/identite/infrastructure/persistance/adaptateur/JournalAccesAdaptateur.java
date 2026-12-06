package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.JournalAccesJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Journal des accès en ajout seul (ADR 0045), chaîné par empreintes (VM-21, ADR 0064) : chaque entrée dans sa propre transaction,
 * pour qu'un refus — dont la transaction de la demande n'aboutit pas — reste inscrit. Le rôle applicatif n'a que
 * {@code SELECT, INSERT} sur la table.
 */
@Repository
public class JournalAccesAdaptateur implements JournalAcces {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant identifiants;
    private final TeteJournalAccesAdaptateur tete;

    public JournalAccesAdaptateur(EntityManager entites, PorteeLocataire portee, GenerateurIdentifiant identifiants,
                                  TeteJournalAccesAdaptateur tete) {
        this.entites = entites;
        this.portee = portee;
        this.identifiants = identifiants;
        this.tete = tete;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void consigner(EvenementAcces evenement) {
        portee.appliquer(evenement.locataire());
        MaillonJournalAcces maillon = tete.maillonSuivant(evenement.locataire(), contenu(evenement));
        MaillonJournalAcces.Contenu contenu = maillon.contenu();
        entites.persist(new JournalAccesJpa(new JournalAccesJpa.Valeurs(identifiants.nouveau(), evenement.locataire().valeur(),
                maillon.horodatage(), contenu.nature(), nul(contenu.sujet()), nul(contenu.methode()), nul(contenu.origine()),
                nul(contenu.detail())), new JournalAccesJpa.Chainage(maillon.rang(), maillon.precedente(), maillon.empreinte())));
    }

    private static MaillonJournalAcces.Contenu contenu(EvenementAcces evenement) {
        return new MaillonJournalAcces.Contenu(evenement.nature().name(), evenement.sujet().map(SujetUtilisateur::valeur).orElse(""),
                evenement.methode().map(MethodeAuthentification::code).orElse(""), evenement.origine().map(AdresseReseau::texte).orElse(""),
                evenement.detail());
    }

    /** Un champ vide est enregistré nul, comme avant la chaîne ; la relecture le rend vide : l'empreinte recalculée est la même. */
    private static String nul(String valeur) {
        return valeur.isEmpty() ? null : valeur;
    }
}
