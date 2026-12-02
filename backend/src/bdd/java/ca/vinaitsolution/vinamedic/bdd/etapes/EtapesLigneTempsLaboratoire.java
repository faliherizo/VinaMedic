package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.JeuDeDonnees;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Mesure;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurMesuree;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.port.AntibiogrammeRepository;
import ca.vinaitsolution.vinamedic.microbiologie.doublure.AntibiogrammeFabrique;
import io.cucumber.java.fr.Et;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ligne du temps de l'usager (VM-08 : EF-12), données du laboratoire et de la microbiologie : hémoculture reçue préliminaire puis
 * finale avec son isolat, analyse suivie désignée par le tenant (aucun code d'observation dans le logiciel) et sa mesure. Les
 * instants de réception sont ceux du jeu {@code ligne-temps.json}, en UTC (le jour affiché est celui de Toronto).
 */
public class EtapesLigneTempsLaboratoire {

    private static final JeuDeDonnees JEU = JeuDeDonnees.charger("ligne-temps");
    private static final Classement CULTURE = new Classement(true, Optional.empty());
    private final Monde monde;
    private final ResultatRepository resultats;
    private final AntibiogrammeRepository antibiogrammes;

    public EtapesLigneTempsLaboratoire(Monde monde, ResultatRepository resultats, AntibiogrammeRepository antibiogrammes) {
        this.monde = monde;
        this.resultats = resultats;
        this.antibiogrammes = antibiogrammes;
    }

    private LocataireId locataire() {
        return new LocataireId(monde.locataire());
    }

    private PatientRef usager() {
        return new PatientRef(UUID.fromString(monde.identifiant("usager")));
    }

    @Et("une hémoculture prélevée pour lui, reçue préliminaire puis finale, et son isolat")
    public void uneHemoculture() {
        ValeurRef hemoculture = new ValeurRef(UUID.randomUUID());
        LocalDateTime prelevement = LocalDateTime.parse(JEU.texte("/culture/prelevement"));
        Resultat culture = Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire(), new Resultat.Rattachement(usager(),
                new OrigineResultat("SIL-P", "L-" + monde.identifiant("usager"))), new VersionResultat(StatutResultat.PRELIMINAIRE,
                Optional.empty(), new VersionResultat.Constats(hemoculture, prelevement, List.of(), List.of(), CULTURE),
                Instant.parse(JEU.texte("/culture/receptionPreliminaire"))));
        resultats.ajouter(culture);
        culture.reviser(usager(), new VersionResultat(StatutResultat.FINAL, Optional.empty(), new VersionResultat.Constats(hemoculture,
                prelevement, List.of(new ValeurRef(UUID.randomUUID())), List.of(), CULTURE),
                Instant.parse(JEU.texte("/culture/receptionFinale"))));
        resultats.mettreAJour(culture);
        antibiogrammes.ajouter(AntibiogrammeFabrique.isolat(locataire(), new AntibiogrammeFabrique.Culture(usager().valeur(),
                culture.id().valeur()), "1", Instant.parse(JEU.texte("/culture/receptionFinale"))));
    }

    @Et("la CRP suivie par l'organisme, mesurée pour lui")
    public void laCrpMesuree() {
        UUID catalogue = UUID.randomUUID();
        UUID crp = UUID.randomUUID();
        var base = ContexteBdd.base();
        base.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (?, ?, 'analyse-suivie', "
                + "'{\"fr-CA\": \"Analyses suivies\"}'::jsonb)").params(monde.locataire(), catalogue).update();
        base.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) VALUES (?, ?, ?, "
                + "'CRP', ?::jsonb, 1, DATE '2020-01-01')").params(monde.locataire(), crp, catalogue, JEU.json("/crp/libelles")).update();
        base.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (?, 'laboratoire.analyses-suivies', ?)")
                .params(monde.locataire(), catalogue).update();
        Mesure mesure = new Mesure(new ValeurRef(crp), new ValeurMesuree(JEU.texte("/crp/valeur")), Optional.of(JEU.texte("/crp/unite")));
        resultats.ajouter(Resultat.recevoir(new ResultatId(UUID.randomUUID()), locataire(), new Resultat.Rattachement(usager(),
                new OrigineResultat("SIL-P", "B-" + monde.identifiant("usager"))), new VersionResultat(StatutResultat.FINAL,
                Optional.empty(), new VersionResultat.Constats(new ValeurRef(UUID.randomUUID()),
                LocalDateTime.parse(JEU.texte("/crp/prelevement")), List.of(), List.of(mesure)),
                Instant.parse(JEU.texte("/crp/reception")))));
    }
}
