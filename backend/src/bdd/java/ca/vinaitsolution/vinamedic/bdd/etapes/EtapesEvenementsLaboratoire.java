package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.entite.Resultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.port.ResultatRepository;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.Classement;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.OrigineResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ResultatId;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.StatutResultat;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.ValeurRef;
import ca.vinaitsolution.vinamedic.laboratoire.domaine.valeur.VersionResultat;
import io.cucumber.java.fr.Alors;
import io.cucumber.java.fr.Quand;
import io.cucumber.java.fr.Étantdonné;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Événements sans culture (VM-16b, EF-27, ADR 0059) : analyse d'événement désignée par l'organisme (catalogue au rôle
 * {@code laboratoire.analyses-evenement}, aucun code dans le logiciel), toxines positives retenues à la réception, comptées par le
 * port publié aux corrélations (premier événement de chaque usager).
 */
public class EtapesEvenementsLaboratoire {

    private final Monde monde;
    private final ResultatRepository resultats;
    private final EvenementsLaboratoire evenements;
    private UUID toxine;
    private ComptesEvenementsVue comptes;

    public EtapesEvenementsLaboratoire(Monde monde, ResultatRepository resultats, EvenementsLaboratoire evenements) {
        this.monde = monde;
        this.resultats = resultats;
        this.evenements = evenements;
    }

    @Étantdonné("l'organisme désigne {texte} comme analyse d'événement")
    public void designerLAnalyse(String libelle) {
        UUID catalogue = UUID.randomUUID();
        toxine = UUID.randomUUID();
        var base = ContexteBdd.base();
        base.sql("INSERT INTO referentiel.catalogue (locataire_id, id, code, libelles) VALUES (?, ?, 'analyse-evenement', "
                + "'{\"fr-CA\": \"Analyses d''événement\"}'::jsonb)").params(monde.locataire(), catalogue).update();
        base.sql("INSERT INTO referentiel.valeur_catalogue (locataire_id, id, catalogue_id, code, libelles, ordre, effet_du) VALUES (?, ?, ?, "
                + "'CDT', jsonb_build_object('fr-CA', ?::text), 1, DATE '2020-01-01')").params(monde.locataire(), toxine, catalogue, libelle)
                .update();
        base.sql("INSERT INTO referentiel.designation_catalogue (locataire_id, role, catalogue_id) VALUES (?, ?, ?)")
                .params(monde.locataire(), EvenementsLaboratoire.ROLE_ANALYSES_EVENEMENT, catalogue).update();
    }

    @Étantdonné("en novembre 2026, deux toxines positives sans culture pour un usager et une pour un autre")
    public void troisToxines() {
        PatientRef premier = new PatientRef(UUID.randomUUID());
        recevoir(premier, "2026-11-03T08:00");
        recevoir(premier, "2026-11-17T08:00");
        recevoir(new PatientRef(UUID.randomUUID()), "2026-11-20T08:00");
    }

    @Quand("les corrélations comptent les événements de la toxine en novembre 2026")
    public void compter() {
        comptes = evenements.compter(new LocataireId(monde.locataire()), LocalDate.parse("2026-11-01"), LocalDate.parse("2026-11-30"),
                new EvenementsLaboratoire.Criteres(Set.of(toxine.toString()), Set.of(), Set.of()));
    }

    @Alors("le laboratoire compte {int} événement(s)")
    public void leLaboratoireCompte(int nombre) {
        assertThat(comptes.depasse()).isFalse();
        assertThat(comptes.total()).isEqualTo(nombre);
    }

    private void recevoir(PatientRef patient, String prelevement) {
        resultats.ajouter(Resultat.recevoir(new ResultatId(UUID.randomUUID()), new LocataireId(monde.locataire()),
                new Resultat.Rattachement(patient, new OrigineResultat("SIL-P", "T-" + UUID.randomUUID())),
                new VersionResultat(StatutResultat.FINAL, Optional.empty(), new VersionResultat.Constats(new ValeurRef(UUID.randomUUID()),
                        LocalDateTime.parse(prelevement), List.of(), List.of(), new Classement(false, Optional.empty(),
                        List.of(new ValeurRef(toxine)))), Instant.parse("2026-11-25T13:00:00Z"))));
    }
}
