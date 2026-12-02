package ca.vinaitsolution.vinamedic.bdd.etapes;

import ca.vinaitsolution.vinamedic.bdd.socle.ContexteBdd;
import ca.vinaitsolution.vinamedic.bdd.socle.Monde;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.parcours.domaine.entite.Sejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.port.SejourRepository;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.ContexteSejour;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.InstallationRef;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.Mouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.NumeroVisite;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.SejourId;
import ca.vinaitsolution.vinamedic.parcours.domaine.valeur.UniteRef;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.entite.Antimicrobien;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AdministrationRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.port.AntimicrobienRepository;
import ca.vinaitsolution.vinamedic.pharmacie.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AdministrationFabrique;
import ca.vinaitsolution.vinamedic.pharmacie.doublure.AntimicrobienFabrique;
import ca.vinaitsolution.vinamedic.support.Jetons;
import io.cucumber.java.fr.Et;
import io.cucumber.java.fr.Étantdonné;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ligne du temps de l'usager (VM-08 : EF-12), données des modules propriétaires : l'usager, son séjour et ses administrations
 * sont posés par les dépôts comme les poseraient les réceptions ADT et RAS (fonctionnalités 04 et 16) ; la composition, la
 * consignation et les refus passent par l'API. Jeu : {@code ligne-temps.json}. Le laboratoire : {@code EtapesLigneTempsLaboratoire}.
 */
public class EtapesLigneTemps {

    private static final LocalTime HEURE_DOSE = LocalTime.of(8, 0);
    private final Monde monde;
    private final AntimicrobienRepository antimicrobiens;
    private final AdministrationRepository administrations;
    private final SejourRepository sejours;

    public EtapesLigneTemps(Monde monde, AntimicrobienRepository antimicrobiens, AdministrationRepository administrations,
                            SejourRepository sejours) {
        this.monde = monde;
        this.antimicrobiens = antimicrobiens;
        this.administrations = administrations;
        this.sejours = sejours;
    }

    private UUID usager() {
        return UUID.fromString(monde.identifiant("usager"));
    }

    @Étantdonné("un usager du tenant, admis le {texte}")
    public void unUsagerAdmis(String admission) {
        Jetons.inscrire(monde.locataire());
        UUID usager = UUID.randomUUID();
        ContexteBdd.base().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1940-01-01', 'PROVISOIRE')").params(monde.locataire(), usager).update();
        monde.retenir("usager", usager.toString());
        sejours.ajouter(Sejour.admettre(new SejourId(UUID.randomUUID()), new LocataireId(monde.locataire()), new ContexteSejour(
                new ca.vinaitsolution.vinamedic.parcours.domaine.valeur.PatientRef(usager), new InstallationRef(UUID.randomUUID()),
                new NumeroVisite("V-" + usager.toString().substring(0, 8))), new Mouvement(new UniteRef(UUID.randomUUID()),
                LocalDate.parse(admission).atTime(HEURE_DOSE), NatureMouvement.ADMISSION)));
    }

    @Et("{texte} administrée par voie IV chaque matin des jours {texte}")
    public void administree(String code, String jours) {
        Antimicrobien molecule = AntimicrobienFabrique.antimicrobien(new LocataireId(monde.locataire()), code);
        antimicrobiens.ajouter(molecule);
        List<String> dates = List.of(jours.split(", "));
        dates.forEach(jour -> {
            LocalDateTime moment = LocalDate.parse(jour).atTime(HEURE_DOSE);
            administrations.ajouter(AdministrationFabrique.ajout(AdministrationFabrique.faits(new PatientRef(usager()), molecule, moment),
                    new LocataireId(monde.locataire()), "ADM-" + moment));
        });
        assertThat(dates).isNotEmpty();
    }

    @Et("la consultation {texte} de l'usager est consignée au journal de preuve")
    public void laConsultationEstConsignee(String nature) {
        assertThat(consultations()).containsExactly(nature);
    }

    @Et("aucune consultation de l'usager n'est consignée")
    public void aucuneConsultation() {
        assertThat(consultations()).isEmpty();
    }

    private List<String> consultations() {
        return ContexteBdd.base().sql("SELECT nature FROM audit.consultation_sensible WHERE patient_id = ?").params(usager())
                .query(String.class).list();
    }
}
