package ca.vinaitsolution.vinamedic.rapport.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.commande.ModifierModeleRapportCommande;
import ca.vinaitsolution.vinamedic.rapport.application.service.RegistreSources;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;

import java.util.Optional;

/** Modifie un modèle de rapport sur la version lue (ADR 0040). */
public class ModifierModeleRapportGestionnaire {

    private final ModeleRapportRepository modeles;
    private final RegistreSources sources;
    private final Horloge horloge;

    public ModifierModeleRapportGestionnaire(ModeleRapportRepository modeles, RegistreSources sources, Horloge horloge) {
        this.modeles = modeles;
        this.sources = sources;
        this.horloge = horloge;
    }

    public VersionAgregat traiter(ModifierModeleRapportCommande commande) {
        ModeleRapport modele = modeles.parId(commande.locataire(), commande.id()).orElseThrow(ModeleRapportIntrouvable::new);
        ErreursValidation erreurs = new ErreursValidation();
        Optional<LibellesRapport> libelles = erreurs.champ(() -> new LibellesRapport(commande.libelles()));
        Optional<SaisieRapportValidator.Validee> saisie = erreurs.champ(() -> SaisieRapportValidator.valider(commande.saisie()));
        erreurs.verifier();
        sources.pour(saisie.orElseThrow().criteres());
        modele.modifier(new ModeleRapport.Definition(libelles.orElseThrow(), saisie.orElseThrow().criteres(), saisie.orElseThrow().periode()),
                new Modification(commande.revue().versionLue(), commande.revue().auteur(), horloge.maintenant()));
        modeles.enregistrer(modele);
        return modele.revision().version();
    }
}
