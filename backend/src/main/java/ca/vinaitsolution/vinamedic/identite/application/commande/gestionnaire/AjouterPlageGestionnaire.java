package ca.vinaitsolution.vinamedic.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.identite.application.commande.AjouterPlageCommande;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.PlageReseauInterne;
import ca.vinaitsolution.vinamedic.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.PlageReseauId;

import java.util.Optional;

/** Plage réseau interne de l'établissement (EF-33) : le second facteur n'y est pas exigé. Journalisé (MT-05). */
public class AjouterPlageGestionnaire {

    private final PlageReseauRepository plages;
    private final GenerateurIdentifiant identifiants;

    public AjouterPlageGestionnaire(PlageReseauRepository plages, GenerateurIdentifiant identifiants) {
        this.plages = plages;
        this.identifiants = identifiants;
    }

    @ModificationConfiguration(domaine = "identite.plage-interne.ajouter")
    public PlageReseauId traiter(AjouterPlageCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<PlageReseau> plage = erreurs.champ(() -> PlageReseauInterne.declarable(PlageReseau.lire(commande.plage())));
        Optional<String> libelle = erreurs.champ(() -> PlageReseauInterne.libelle(commande.libelle()));
        erreurs.verifier();
        PlageReseauId id = new PlageReseauId(identifiants.nouveau());
        plages.ajouter(new PlageReseauInterne(id, commande.locataire(), plage.orElseThrow(), libelle.orElseThrow()));
        return id;
    }
}
