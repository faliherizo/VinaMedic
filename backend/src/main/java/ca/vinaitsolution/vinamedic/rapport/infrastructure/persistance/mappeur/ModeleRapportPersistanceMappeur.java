package ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.rapport.application.mappeur.ModeleRapportVueMappeur;
import ca.vinaitsolution.vinamedic.rapport.application.vue.ModeleRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CodeModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.CriteresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.FiltresRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.LibellesRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.ModeleRapportId;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeModele;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.PeriodeRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.valeur.TypeRapport;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.persistance.jpa.ModeleRapportJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Passage entre un modèle de rapport et sa ligne ; libellés et critères en JSON. */
@Component
public class ModeleRapportPersistanceMappeur {

    private static final TypeReference<Map<String, String>> LIBELLES = new TypeReference<>() {
    };

    /** Critères enregistrés : filtres, regroupement, période fixe ou glissante. */
    record CriteresJson(Map<String, List<String>> filtres, String regroupement, LocalDate du, LocalDate au, Integer joursGlissants) {
    }

    private final JsonMapper json;

    public ModeleRapportPersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public ModeleRapportJpa jpa(ModeleRapport modele) {
        Revision revision = modele.revision();
        return new ModeleRapportJpa(new ModeleRapportJpa.Ligne(modele.identite().locataire().valeur(), modele.identite().id().valeur(),
                modele.identite().code().valeur(), contenu(modele.definition()), new ModeleRapportJpa.Revision(revision.version().numero(),
                revision.auteur().map(Acteur::sujet).orElse(null), revision.le())));
    }

    public ModeleRapportJpa.Contenu contenu(ModeleRapport.Definition definition) {
        PeriodeModele periode = definition.periode();
        CriteresRapport criteres = definition.criteres();
        CriteresJson enregistres = new CriteresJson(criteres.filtres().valeurs().entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entree -> entree.getValue().stream().sorted().toList())),
                criteres.regroupement().orElse(null), periode.fixe().map(PeriodeRapport::du).orElse(null),
                periode.fixe().map(PeriodeRapport::au).orElse(null), periode.joursGlissants().orElse(null));
        return new ModeleRapportJpa.Contenu(json.writeValueAsString(definition.libelles().parLangue()), criteres.type().name(),
                json.writeValueAsString(enregistres));
    }

    public ModeleRapport modele(ModeleRapportJpa jpa) {
        ModeleRapportJpa.Ligne ligne = jpa.ligne();
        CriteresJson criteres = json.readValue(ligne.contenu().criteres(), CriteresJson.class);
        PeriodeModele periode = criteres.joursGlissants() == null ? PeriodeModele.fixe(new PeriodeRapport(criteres.du(), criteres.au()))
                : PeriodeModele.glissante(criteres.joursGlissants());
        return new ModeleRapport(new ModeleRapport.Identite(new ModeleRapportId(ligne.id()), new LocataireId(ligne.locataireId()),
                new CodeModeleRapport(ligne.code())), new ModeleRapport.Definition(new LibellesRapport(json.readValue(ligne.contenu().libelles(),
                LIBELLES)), new CriteresRapport(TypeRapport.lire(ligne.contenu().type()), filtres(criteres),
                Optional.ofNullable(criteres.regroupement())), periode), revision(ligne.revision()));
    }

    public ModeleRapportVue vue(ModeleRapportJpa jpa) {
        return ModeleRapportVueMappeur.vue(modele(jpa));
    }

    public static Revision revision(ModeleRapportJpa.Revision revision) {
        return revision(revision.version(), revision.par(), revision.le());
    }

    public static Revision revision(long version, String par, Instant le) {
        return new Revision(new VersionAgregat(version), Optional.ofNullable(par).map(Acteur::new), le);
    }

    private static FiltresRapport filtres(CriteresJson criteres) {
        Map<String, List<String>> enregistres = Optional.ofNullable(criteres.filtres()).orElse(Map.of());
        return new FiltresRapport(enregistres.entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                entree -> Set.copyOf(entree.getValue()))));
    }
}
