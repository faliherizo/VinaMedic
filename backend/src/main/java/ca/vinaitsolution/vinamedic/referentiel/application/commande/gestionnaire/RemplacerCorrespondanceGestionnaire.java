package ca.vinaitsolution.vinamedic.referentiel.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.referentiel.application.commande.RemplacerCorrespondanceCommande;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinamedic.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.domaine.exception.CorrespondanceIntrouvable;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinamedic.referentiel.domaine.valeur.CorrespondanceId;

/** Remplace une correspondance (MT-04, CA-5) : l'ancienne est fermée à la date, la nouvelle s'ouvre le même jour. */
public class RemplacerCorrespondanceGestionnaire {

    private final ValeurCatalogueRepository valeurs;
    private final CorrespondanceRepository correspondances;
    private final GenerateurIdentifiant generateur;

    public RemplacerCorrespondanceGestionnaire(ValeurCatalogueRepository valeurs,
                                               CorrespondanceRepository correspondances,
                                               GenerateurIdentifiant generateur) {
        this.valeurs = valeurs;
        this.correspondances = correspondances;
        this.generateur = generateur;
    }

    @ModificationConfiguration(domaine = "referentiel.correspondance.remplacer")
    public CorrespondanceId traiter(RemplacerCorrespondanceCommande commande) {
        Correspondance ancienne = correspondances.charger(commande.locataire(), commande.correspondance())
                .filter(trouvee -> trouvee.appartientA(commande.catalogue()))
                .orElseThrow(CorrespondanceIntrouvable::new);
        ValeurCatalogue cible = valeurs.charger(commande.locataire(), commande.nouvelleValeur())
                .orElseThrow(() -> ValidationEchouee.surLeChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
        Correspondance remplacante = ancienne.remplacerPar(cible, new CorrespondanceId(generateur.nouveau()),
                commande.date());
        correspondances.remplacer(ancienne, remplacante);
        return remplacante.id();
    }
}
