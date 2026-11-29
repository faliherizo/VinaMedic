package ca.vinaitsolution.vinamedic.suivi.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.suivi.application.commande.ModifierUsagerListeCommande;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeListes;
import ca.vinaitsolution.vinamedic.suivi.application.service.PorteeUsagers;
import ca.vinaitsolution.vinamedic.suivi.domaine.entite.EntreeListe;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.EntreeIntrouvable;
import ca.vinaitsolution.vinamedic.suivi.domaine.port.EntreeListeRepository;

/** Annote, retire ou réinscrit un usager (dans la portée d'installation) d'une liste visible, sur la version lue de son entrée (EF-09, CA-3, ADR 0040). */
public class ModifierUsagerListeGestionnaire {

    private final PorteeListes portee;
    private final EntreeListeRepository entrees;
    private final Horloge horloge;
    private final PorteeUsagers usagers;

    public ModifierUsagerListeGestionnaire(PorteeListes portee, EntreeListeRepository entrees, Horloge horloge,
                                           PorteeUsagers usagers) {
        this.portee = portee;
        this.entrees = entrees;
        this.horloge = horloge;
        this.usagers = usagers;
    }

    public VersionAgregat traiter(ModifierUsagerListeCommande commande) {
        EntreeListe.Cle cle = new EntreeListe.Cle(commande.locataire(), commande.liste(), commande.usager());
        portee.visible(cle.locataire(), cle.liste());
        usagers.exigerVisible(cle.locataire(), cle.usager(), PorteeListes.GERER);
        EntreeListe entree = entrees.parCle(cle).orElseThrow(EntreeIntrouvable::new);
        EntreeListe modifiee = entree.modifier(commande.saisie(), new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        entrees.enregistrer(modifiee, commande.versionLue());
        return modifiee.revision().version();
    }
}
