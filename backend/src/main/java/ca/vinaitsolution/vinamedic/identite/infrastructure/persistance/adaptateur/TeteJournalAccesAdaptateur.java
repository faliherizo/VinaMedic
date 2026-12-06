package ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.depot.TeteJournalAccesDepot;
import ca.vinaitsolution.vinamedic.identite.infrastructure.persistance.jpa.TeteJournalAccesJpa;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Maillon suivant de la chaîne du journal des accès (VM-21, ADR 0064) : tête du tenant créée au besoin puis verrouillée
 * {@code FOR UPDATE}, horodatage pris sous le verrou et strictement postérieur à celui de la tête — l'ordre des rangs est celui des
 * horodatages, même entre instances aux horloges divergentes, et la rétention, qui retire les plus anciens horodatages, ne troue
 * jamais la chaîne —, tête avancée dans la transaction de l'écriture.
 */
@Component
public class TeteJournalAccesAdaptateur {

    private final TeteJournalAccesDepot tetes;
    private final EmpreinteJournalAcces empreinte;
    private final Horloge horloge;

    public TeteJournalAccesAdaptateur(TeteJournalAccesDepot tetes, EmpreinteJournalAcces empreinte, Horloge horloge) {
        this.tetes = tetes;
        this.empreinte = empreinte;
        this.horloge = horloge;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public MaillonJournalAcces maillonSuivant(LocataireId locataire, MaillonJournalAcces.Contenu contenu) {
        tetes.initialiser(locataire.valeur(), TeteJournalAcces.INITIALE.empreinte());
        TeteJournalAccesJpa tete = tetes.verrouiller(locataire.valeur()).orElseThrow();
        MaillonJournalAcces maillon = MaillonJournalAcces.suivant(new TeteJournalAcces(tete.rang(), tete.empreinte()),
                MaillonJournalAcces.horodatageApres(tete.horodatage(), horloge.maintenant()), contenu, empreinte::empreinte);
        tete.avancer(maillon.rang(), maillon.empreinte(), maillon.horodatage());
        return maillon;
    }
}
