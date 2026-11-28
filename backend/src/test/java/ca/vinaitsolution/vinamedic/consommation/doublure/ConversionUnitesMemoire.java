package ca.vinaitsolution.vinamedic.consommation.doublure;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConversionUniteLecture;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConversionUniteVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.entite.ConversionUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.ConversionDejaDefinie;
import ca.vinaitsolution.vinamedic.consommation.domaine.exception.VolumeDepasse;
import ca.vinaitsolution.vinamedic.consommation.domaine.port.ConversionUniteRepository;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.CodeUnite;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.TableConversions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Doublure des conversions d'unités ; même contrat que les adaptateurs JPA (unicité non orientée, tri, isolation). */
public final class ConversionUnitesMemoire implements ConversionUniteRepository, ConversionUniteLecture {

    private final List<ConversionUnite> conversions = new ArrayList<>();

    @Override
    public void ajouter(ConversionUnite conversion) {
        if (existe(conversion.locataire(), conversion.definition().source(), conversion.definition().cible())) {
            throw new ConversionDejaDefinie();
        }
        conversions.add(conversion);
    }

    @Override
    public boolean existe(LocataireId locataire, CodeUnite une, CodeUnite autre) {
        return du(locataire).stream().anyMatch(conversion -> relie(conversion, une, autre) || relie(conversion, autre, une));
    }

    @Override
    public long nombre(LocataireId locataire) {
        return du(locataire).size();
    }

    @Override
    public TableConversions table(LocataireId locataire) {
        if (du(locataire).size() > MAXIMUM) {
            throw new VolumeDepasse();
        }
        return new TableConversions(du(locataire).stream().map(ConversionUnite::enConversion).toList());
    }

    @Override
    public Page<ConversionUniteVue> lister(LocataireId locataire, Pagination pagination) {
        List<ConversionUniteVue> triees = du(locataire).stream()
                .sorted(Comparator.comparing((ConversionUnite conversion) -> conversion.definition().source().valeur())
                        .thenComparing(conversion -> conversion.definition().cible().valeur()))
                .map(conversion -> new ConversionUniteVue(conversion.id().valeur(), conversion.definition().source().valeur(),
                        conversion.definition().cible().valeur(), conversion.definition().facteur().valeur()))
                .toList();
        return new Page<>(triees.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), triees.size());
    }

    private List<ConversionUnite> du(LocataireId locataire) {
        return conversions.stream().filter(conversion -> conversion.locataire().equals(locataire)).toList();
    }

    private static boolean relie(ConversionUnite conversion, CodeUnite source, CodeUnite cible) {
        return conversion.definition().source().equals(source) && conversion.definition().cible().equals(cible);
    }
}
