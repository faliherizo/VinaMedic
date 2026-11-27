package ca.vinaitsolution.vinamedic.retention.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.retention.application.port.DispositionLecture;
import ca.vinaitsolution.vinamedic.retention.application.vue.DispositionVue;
import ca.vinaitsolution.vinamedic.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinamedic.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinamedic.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinamedic.retention.domaine.valeur.DispositionId;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Demandes de disposition en mémoire, même contrat que l'adaptateur JPA (copies défensives). */
public final class DispositionMemoire implements DispositionRepository, DispositionLecture {

    private final Map<DispositionId, Disposition> dispositions = new LinkedHashMap<>();

    @Override
    public void ajouter(Disposition disposition) {
        dispositions.put(disposition.demande().id(), copie(disposition));
    }

    @Override
    public Optional<Disposition> charger(LocataireId locataire, DispositionId disposition) {
        return Optional.ofNullable(dispositions.get(disposition)).filter(trouvee -> trouvee.demande().locataire().equals(locataire))
                .map(DispositionMemoire::copie);
    }

    @Override
    public void mettreAJour(Disposition disposition) {
        if (charger(disposition.demande().locataire(), disposition.demande().id()).isEmpty()) {
            throw new DispositionIntrouvable();
        }
        dispositions.put(disposition.demande().id(), copie(disposition));
    }

    @Override
    public Page<DispositionVue> lister(LocataireId locataire, Pagination pagination) {
        List<DispositionVue> du = dispositions.values().stream().filter(disposition -> disposition.demande().locataire().equals(locataire))
                .sorted(Comparator.comparing((Disposition disposition) -> disposition.demande().le()).reversed()).map(DispositionMemoire::vue)
                .toList();
        return new Page<>(du.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(), pagination.taille(),
                du.size());
    }

    private static Disposition copie(Disposition disposition) {
        return new Disposition(disposition.demande(), disposition.approbation());
    }

    private static DispositionVue vue(Disposition disposition) {
        Disposition.Demande demande = disposition.demande();
        return new DispositionVue(demande.id().valeur(), demande.categorie().name(), demande.categorie().famille().name(),
                new DispositionVue.Demande(demande.demandeur().sujet(), demande.le()), disposition.approbation()
                .map(approbation -> new DispositionVue.Approbation(approbation.approbateur().sujet(), approbation.le(), approbation.volume())));
    }
}
