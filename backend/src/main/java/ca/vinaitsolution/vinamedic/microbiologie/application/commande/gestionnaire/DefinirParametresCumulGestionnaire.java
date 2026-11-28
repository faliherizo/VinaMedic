package ca.vinaitsolution.vinamedic.microbiologie.application.commande.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinamedic.commun.application.port.Horloge;
import ca.vinaitsolution.vinamedic.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.CataloguesLaboratoire;
import ca.vinaitsolution.vinamedic.microbiologie.application.commande.DefinirParametresCumulCommande;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.ParametresCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.ParametresCumulRepository;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.SeuilIsolats;
import ca.vinaitsolution.vinamedic.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinamedic.referentiel.application.vue.ValeurCatalogueVue;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Le tenant définit le seuil minimal et les spécimens de dépistage de son antibiogramme cumulé (VM-14) : une nouvelle version,
 * sur la version lue seulement (ADR 0040) ; un spécimen doit être une valeur du catalogue des spécimens du laboratoire. Journalisé
 * (MT-05).
 */
public class DefinirParametresCumulGestionnaire {

    static final String SPECIMEN_INCONNU = "microbiologie.cumul.specimen-inconnu";
    static final String REQUIS = "commun.validation.requis";

    private final ParametresCumulRepository parametres;
    private final CataloguesLaboratoire laboratoire;
    private final ValeursCatalogue catalogues;
    private final Horloge horloge;

    public DefinirParametresCumulGestionnaire(ParametresCumulRepository parametres, CataloguesLaboratoire laboratoire,
                                              ValeursCatalogue catalogues, Horloge horloge) {
        this.parametres = parametres;
        this.laboratoire = laboratoire;
        this.catalogues = catalogues;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "microbiologie.cumul.parametrer")
    public VersionAgregat traiter(DefinirParametresCumulCommande commande) {
        LocataireId locataire = commande.locataire();
        ErreursValidation erreurs = new ErreursValidation();
        if (commande.seuilMinimal().isEmpty()) {
            erreurs.ajouter("seuilMinimal", REQUIS);
        }
        Optional<SeuilIsolats> seuil = commande.seuilMinimal().flatMap(valeur -> erreurs.champ(() -> new SeuilIsolats(valeur)));
        Set<UUID> specimens = new LinkedHashSet<>(commande.specimensDepistage());
        Optional<ParametresCumul.Definition> definition = seuil.flatMap(valide -> erreurs.champ(
                () -> new ParametresCumul.Definition(valide, specimens)));
        if (!connus(locataire).containsAll(specimens)) {
            erreurs.ajouter("specimensDepistage", SPECIMEN_INCONNU);
        }
        erreurs.verifier();
        ParametresCumul courants = parametres.charger(locataire);
        courants.redefinir(definition.orElseThrow(), new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return courants.revision().version();
    }

    private Set<UUID> connus(LocataireId locataire) {
        List<ValeurCatalogueVue> valeurs = laboratoire.catalogueSpecimens(locataire)
                .map(catalogue -> catalogues.valeurs(locataire, catalogue)).orElse(List.of());
        return valeurs.stream().map(ValeurCatalogueVue::id).collect(Collectors.toSet());
    }
}
