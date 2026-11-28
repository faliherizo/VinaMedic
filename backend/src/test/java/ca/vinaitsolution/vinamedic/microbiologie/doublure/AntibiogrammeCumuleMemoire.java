package ca.vinaitsolution.vinamedic.microbiologie.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.microbiologie.application.critere.CriteresPerimetreCumul;
import ca.vinaitsolution.vinamedic.microbiologie.application.port.AntibiogrammeCumuleLecture;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.CompteurCumulVue;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.entite.Antibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.service.ReglesCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatCandidat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.StatutAntibiogramme;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.VersionAntibiogramme;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Doublure de la lecture de l'antibiogramme cumulé : applique les règles du domaine ({@link ReglesCumul}) aux antibiogrammes de la
 * doublure des antibiogrammes ; même contrat observable que la requête SQL (contrat partagé).
 */
public final class AntibiogrammeCumuleMemoire implements AntibiogrammeCumuleLecture {

    private static final Set<StatutAntibiogramme> DEFINITIFS = Set.of(StatutAntibiogramme.FINAL, StatutAntibiogramme.CORRIGE);

    private final AntibiogrammesMemoire stockage;

    public AntibiogrammeCumuleMemoire(AntibiogrammesMemoire stockage) {
        this.stockage = stockage;
    }

    @Override
    public List<CompteurCumulVue> compter(LocataireId locataire, CriteresPerimetreCumul perimetre) {
        List<IsolatCandidat> premiers = ReglesCumul.premiersIsolats(stockage.tous().stream()
                .filter(antibiogramme -> antibiogramme.locataire().equals(locataire))
                .filter(antibiogramme -> estRetenu(antibiogramme, perimetre)).map(AntibiogrammeCumuleMemoire::candidat).toList());
        Map<UUID, Integer> isolats = ReglesCumul.isolatsParOrganisme(premiers);
        return ReglesCumul.compter(premiers).entrySet().stream().map(entree -> new CompteurCumulVue(entree.getKey().organisme(),
                isolats.get(entree.getKey().organisme()), entree.getKey().antimicrobien().valeur(), entree.getValue().sensibles(),
                entree.getValue().intermediaires(), entree.getValue().resistants())).toList();
    }

    private static boolean estRetenu(Antibiogramme antibiogramme, CriteresPerimetreCumul perimetre) {
        VersionAntibiogramme courante = antibiogramme.courante();
        LocalDateTime preleve = courante.constats().preleveLe();
        UUID specimen = courante.constats().typeSpecimen();
        return DEFINITIFS.contains(courante.statut()) && !preleve.isBefore(perimetre.periode().debut())
                && preleve.isBefore(perimetre.periode().fin())
                && contient(perimetre.installations(), antibiogramme.rattachement().installation())
                && contient(perimetre.typesSpecimen(), specimen) && contient(perimetre.organismes(), courante.constats().organisme())
                && !perimetre.specimensExclus().contains(specimen) && estPresent(courante, perimetre);
    }

    private static boolean estPresent(VersionAntibiogramme courante, CriteresPerimetreCumul perimetre) {
        LocalDateTime preleve = courante.constats().preleveLe();
        return perimetre.presences().map(presences -> presences.stream().anyMatch(presence -> courante.constats().sejour()
                .filter(presence.sejourId()::equals).isPresent() && !preleve.isBefore(presence.debut())
                && preleve.isBefore(presence.fin()))).orElse(true);
    }

    private static boolean contient(Set<UUID> filtre, UUID valeur) {
        return filtre.isEmpty() || filtre.contains(valeur);
    }

    private static IsolatCandidat candidat(Antibiogramme antibiogramme) {
        VersionAntibiogramme courante = antibiogramme.courante();
        return new IsolatCandidat(antibiogramme.id().valeur(), antibiogramme.rattachement().patient().valeur(),
                courante.constats().organisme(), courante.constats().preleveLe(), courante.constats().sensibilites().stream()
                .map(ligne -> new IsolatCandidat.Ligne(ligne.antimicrobien(), ligne.interpretation())).toList());
    }
}
