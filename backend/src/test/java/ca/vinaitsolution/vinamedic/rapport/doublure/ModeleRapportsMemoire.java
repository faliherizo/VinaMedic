package ca.vinaitsolution.vinamedic.rapport.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.rapport.application.mappeur.ModeleRapportVueMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.port.ModeleRapportLecture;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportExistant;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModeleRapportIntrouvable;
import ca.vinaitsolution.vinamedic.rapport.domaine.exception.ModelesRapportComplets;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure en mémoire des modèles de rapport (VM-15) : mêmes règles observables que l'adaptateur (code unique, 200 par tenant,
 * écriture sur la version chargée, isolement du tenant) ; relus par reconstitution, comme depuis la base.
 */
public final class ModeleRapportsMemoire implements ModeleRapportRepository, ModeleRapportLecture {

    private final Map<ModeleRapportId, ModeleRapport> modeles = new LinkedHashMap<>();

    @Override
    public void ajouter(ModeleRapport modele) {
        LocataireId locataire = modele.identite().locataire();
        if (duTenant(locataire).size() >= ModeleRapport.MODELES_MAXIMAUX) {
            throw new ModelesRapportComplets();
        }
        if (duTenant(locataire).stream().anyMatch(autre -> autre.identite().code().equals(modele.identite().code()))) {
            throw new ModeleRapportExistant();
        }
        modeles.put(modele.identite().id(), copie(modele));
    }

    @Override
    public void enregistrer(ModeleRapport modele) {
        ModeleRapport enregistre = parId(modele.identite().locataire(), modele.identite().id())
                .orElseThrow(ModeleRapportIntrouvable::new);
        if (!enregistre.revision().version().equals(modele.versionChargee())) {
            throw enregistre.revision().concurrente();
        }
        modeles.put(modele.identite().id(), copie(modele));
    }

    @Override
    public Optional<ModeleRapport> parId(LocataireId locataire, ModeleRapportId id) {
        return Optional.ofNullable(modeles.get(id)).filter(modele -> modele.identite().locataire().equals(locataire))
                .map(ModeleRapportsMemoire::copie);
    }

    @Override
    public List<ModeleRapportVue> lister(LocataireId locataire) {
        return duTenant(locataire).stream().sorted(Comparator.comparing(modele -> modele.identite().code().valeur()))
                .map(ModeleRapportVueMappeur::vue).toList();
    }

    private List<ModeleRapport> duTenant(LocataireId locataire) {
        return modeles.values().stream().filter(modele -> modele.identite().locataire().equals(locataire)).toList();
    }

    private static ModeleRapport copie(ModeleRapport modele) {
        return new ModeleRapport(modele.identite(), modele.definition(), modele.revision());
    }
}
