package ca.vinaitsolution.vinamedic.rapport.infrastructure.dimension.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.PrescripteursConnus;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.rapport.application.port.ValeursDimension;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ValeurFiltreVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Médecins prescripteurs transmis par la pharmacie (VM-18, EF-04) : filtre « medecins » de la consommation. Libellé « nom
 * (identifiant) », l'identifiant seul sans nom transmis ; le nom d'une personne ne se traduit pas, il vaut pour chaque langue.
 */
@Component
public class DimensionMedecinsAdaptateur implements ValeursDimension {

    /** Borne de la liste proposée (VM-15b : une liste bornée) ; au-delà, la recherche du formulaire reste utile. */
    static final int LIMITE = 500;

    private final PrescripteursConnus prescripteurs;

    public DimensionMedecinsAdaptateur(PrescripteursConnus prescripteurs) {
        this.prescripteurs = prescripteurs;
    }

    @Override
    public Set<String> dimensions() {
        return Set.of("medecins");
    }

    @Override
    public List<ValeurFiltreVue> valeurs(LocataireId locataire, String dimension) {
        return prescripteurs.prescripteurs(locataire, LIMITE).stream()
                .map(prescripteur -> new ValeurFiltreVue(prescripteur.identifiant(), Map.of("fr-CA", libelle(prescripteur))))
                .toList();
    }

    static String libelle(PrescripteurVue prescripteur) {
        return prescripteur.nom().map(nom -> nom + " (" + prescripteur.identifiant() + ")").orElse(prescripteur.identifiant());
    }
}
