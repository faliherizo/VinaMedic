package ca.vinaitsolution.vinamedic.consommation.application.mappeur;

import ca.vinaitsolution.vinamedic.consommation.application.vue.MedecinConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreAntibiotiquesVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.IndicateursConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LieuConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.LigneConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.MoleculeFenetreVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.NonCalculableVue;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AntibiotiquesInfection;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.AxeRegroupement;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.DemandeConsommation;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.FenetreAntibiotiques;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.Indicateurs;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.MoleculeFenetre;
import ca.vinaitsolution.vinamedic.consommation.domaine.valeur.ResultatConsommation;
import ca.vinaitsolution.vinamedic.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienDddVue;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Résultats du domaine → vues, lieux nommés par {@code organisation} et molécules par {@code pharmacie}. */
public final class ConsommationVueMappeur {

    /** Ordre de l'écran : installation (code), unité (code), molécule (code), classe ATC, voie. */
    private static final Comparator<LigneConsommationVue> ORDRE = Comparator
            .comparing((LigneConsommationVue ligne) -> code(ligne.installation()))
            .thenComparing(ligne -> code(ligne.unite()))
            .thenComparing(ligne -> ligne.molecule().map(MoleculeConsommationVue::code).orElse(""))
            .thenComparing(ligne -> ligne.classeAtc().orElse(""))
            .thenComparing(ligne -> ligne.voie().orElse(""))
            .thenComparing(ligne -> ligne.medecin().map(MedecinConsommationVue::identifiant).orElse(""));

    private ConsommationVueMappeur() {
    }

    public static ConsommationVue consommation(DemandeConsommation demande, ResultatConsommation resultat, Libelles libelles) {
        List<LigneConsommationVue> lignes = resultat.lignes().stream().map(ligne -> ligne(ligne, libelles)).sorted(ORDRE).toList();
        List<NonCalculableVue> nonCalculables = resultat.nonCalculables().stream().map(non -> new NonCalculableVue(
                non.motif().name(), non.administrations(), List.copyOf(non.molecules()))).toList();
        List<String> axes = demande.axes().stream().sorted().map(AxeRegroupement::name).toList();
        return new ConsommationVue(demande.periode().du(), demande.periode().au(), axes, resultat.joursPresence(),
                indicateurs(resultat.total()), lignes, nonCalculables);
    }

    public static AntibiotiquesInfectionVue antibiotiques(AntibiotiquesInfection antibiotiques, Libelles libelles) {
        return new AntibiotiquesInfectionVue(antibiotiques.fenetre().episodeLe(), antibiotiques.fenetre().joursAvant(),
                antibiotiques.fenetre().joursPendant(), fenetre(antibiotiques.avant(), libelles),
                fenetre(antibiotiques.pendant(), libelles));
    }

    public static MoleculeConsommationVue molecule(AntimicrobienDddVue antimicrobien) {
        return new MoleculeConsommationVue(antimicrobien.code(), Optional.ofNullable(antimicrobien.abreviation()),
                antimicrobien.libelles(), Optional.ofNullable(antimicrobien.classeAtc()));
    }

    private static LigneConsommationVue ligne(ResultatConsommation.Ligne ligne, Libelles libelles) {
        return new LigneConsommationVue(ligne.cle().installation().map(libelles::lieu), ligne.cle().unite().map(libelles::lieu),
                ligne.cle().molecule().map(libelles::molecule), ligne.cle().classeAtc(), ligne.cle().voie(), ligne.joursPresence(),
                indicateurs(ligne.indicateurs()), ligne.cle().medecin().map(medecin -> new MedecinConsommationVue(medecin.identifiant(),
                        medecin.nom())));
    }

    private static IndicateursConsommationVue indicateurs(Indicateurs indicateurs) {
        return new IndicateursConsommationVue(indicateurs.ddd(), indicateurs.dot(), indicateurs.lot(),
                indicateurs.pour1000().ddd(), indicateurs.pour1000().dot(), indicateurs.pour1000().lot(),
                indicateurs.administrations(), indicateurs.administrationsSansDdd());
    }

    private static FenetreAntibiotiquesVue fenetre(FenetreAntibiotiques fenetre, Libelles libelles) {
        return new FenetreAntibiotiquesVue(fenetre.jours().du(), fenetre.jours().au(), fenetre.lot(),
                fenetre.molecules().stream().map(molecule -> molecule(molecule, libelles)).toList());
    }

    private static MoleculeFenetreVue molecule(MoleculeFenetre molecule, Libelles libelles) {
        return new MoleculeFenetreVue(libelles.molecule(molecule.molecule()), molecule.jours(), molecule.administrations(),
                molecule.ddd(), molecule.administrationsSansDdd(), molecule.etendue().du(), molecule.etendue().au(),
                List.copyOf(molecule.voies()));
    }

    private static String code(Optional<LieuConsommationVue> lieu) {
        return lieu.flatMap(LieuConsommationVue::code).orElse("");
    }

    /** Noms des lieux et des molécules lus une fois par calcul ; un lieu ou un code inconnu reste identifié sans nom. */
    public record Libelles(Map<UUID, LieuConsommationVue> lieux, Map<String, MoleculeConsommationVue> molecules) {

        public Libelles {
            lieux = Map.copyOf(lieux);
            molecules = Map.copyOf(molecules);
        }

        public static Libelles de(List<AntimicrobienDddVue> catalogue, List<InstallationVue> installations,
                                  List<UniteVue> unites) {
            Map<UUID, LieuConsommationVue> lieux = new HashMap<>();
            installations.forEach(installation -> lieux.put(installation.id(), lieu(installation.id(), installation.code(),
                    installation.nom())));
            unites.forEach(unite -> lieux.put(unite.id(), lieu(unite.id(), unite.code(), unite.nom())));
            return new Libelles(lieux, catalogue.stream().map(ConsommationVueMappeur::molecule)
                    .collect(Collectors.toMap(MoleculeConsommationVue::code, Function.identity())));
        }

        LieuConsommationVue lieu(UUID id) {
            return lieux.getOrDefault(id, new LieuConsommationVue(id, Optional.empty(), Optional.empty()));
        }

        MoleculeConsommationVue molecule(String code) {
            return molecules.getOrDefault(code, new MoleculeConsommationVue(code, Optional.empty(), Map.of(), Optional.empty()));
        }

        private static LieuConsommationVue lieu(UUID id, String code, String nom) {
            return new LieuConsommationVue(id, Optional.of(code), Optional.of(nom));
        }
    }
}
