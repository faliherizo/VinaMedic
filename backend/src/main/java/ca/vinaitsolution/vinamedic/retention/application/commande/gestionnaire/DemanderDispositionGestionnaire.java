package ca.vinaitsolution.vinamedic.retention.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.retention.application.commande.DemanderDispositionCommande;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinamedic.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.DispositionId;

/** Demande la disposition des archives échues d'une catégorie clinique ou de surveillance (MT-08 c, règle 4) : rien n'est détruit ici. */
public class DemanderDispositionGestionnaire {

    static final String CATEGORIE_INCONNUE = "retention.categorie-inconnue";

    private final DispositionRepository dispositions;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;

    public DemanderDispositionGestionnaire(DispositionRepository dispositions, GenerateurIdentifiant generateur, Horloge horloge) {
        this.dispositions = dispositions;
        this.generateur = generateur;
        this.horloge = horloge;
    }

    public DispositionId traiter(DemanderDispositionCommande commande) {
        CategorieRetention categorie = commande.categorie().flatMap(CategorieRetention::parNom)
                .orElseThrow(() -> ValidationEchouee.surLeChamp("categorie", CATEGORIE_INCONNUE));
        Disposition disposition = Disposition.demander(new Disposition.Demande(new DispositionId(generateur.nouveau()), commande.locataire(),
                categorie, commande.demandeur(), horloge.maintenant()));
        dispositions.ajouter(disposition);
        return disposition.demande().id();
    }
}
