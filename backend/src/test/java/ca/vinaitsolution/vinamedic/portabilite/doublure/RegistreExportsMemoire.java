package ca.vinaitsolution.vinamedic.portabilite.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.portabilite.application.port.ExportLecture;
import ca.vinaitsolution.vinamedic.portabilite.application.vue.ExportVue;
import ca.vinaitsolution.vinamedic.portabilite.domaine.entite.DemandeExport;
import ca.vinaitsolution.vinamedic.portabilite.domaine.port.RegistreExportsRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Registre des exports en mémoire, même contrat que l'adaptateur JPA. */
public final class RegistreExportsMemoire implements RegistreExportsRepository, ExportLecture {

    private final List<DemandeExport> demandes = new ArrayList<>();

    @Override
    public void consigner(DemandeExport demande) {
        demandes.add(demande);
    }

    @Override
    public Page<ExportVue> lister(LocataireId locataire, Pagination pagination) {
        List<ExportVue> du = demandes.stream().filter(demande -> demande.locataire().equals(locataire))
                .sorted(Comparator.comparing(DemandeExport::demandeeLe).reversed()).map(demande -> new ExportVue(demande.id().valeur(),
                        demande.acteur().sujet(), demande.motif().valeur(), demande.demandeeLe())).toList();
        return new Page<>(du.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(), pagination.taille(),
                du.size());
    }
}
