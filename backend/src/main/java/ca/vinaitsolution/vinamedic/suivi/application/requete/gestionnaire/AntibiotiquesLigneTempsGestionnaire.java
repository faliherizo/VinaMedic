package ca.vinaitsolution.vinamedic.suivi.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsPatient;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.AntimicrobienPublieVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.ConsommationJourVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PeriodeAdministrationsVue;
import ca.vinaitsolution.vinamedic.suivi.application.mappeur.LibellesMappeur;
import ca.vinaitsolution.vinamedic.suivi.application.vue.LigneTempsVue;
import ca.vinaitsolution.vinamedic.suivi.domaine.exception.LigneTempsTropVolumineuse;
import ca.vinaitsolution.vinamedic.suivi.domaine.service.ContinuiteAdministrations;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.FenetreJours;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.JourAdministre;
import ca.vinaitsolution.vinamedic.suivi.domaine.valeur.PeriodeAntibiotique;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Antibiotiques de la ligne du temps (VM-08, CA-2) : administrations en vigueur agrégées par jour × molécule × voie × unité (port
 * {@code AdministrationsPatient#parJour}), lues avec une marge autour de la fenêtre, puis la règle de continuité du domaine. Au plus
 * {@value #LIGNES_MAXIMALES} lignes (pages de 100) ; au-delà, refus explicite.
 */
public class AntibiotiquesLigneTempsGestionnaire {

    public static final int LIGNES_MAXIMALES = 3_000;

    private final AdministrationsPatient administrations;
    private final ContinuiteAdministrations continuite;
    private final LibellesLigneTempsGestionnaire libelles;

    public AntibiotiquesLigneTempsGestionnaire(AdministrationsPatient administrations, ContinuiteAdministrations continuite,
                                               LibellesLigneTempsGestionnaire libelles) {
        this.administrations = administrations;
        this.continuite = continuite;
        this.libelles = libelles;
    }

    List<LigneTempsVue.AntibiotiqueVue> antibiotiques(LocataireId locataire, UUID patient, FenetreJours fenetre) {
        List<PeriodeAntibiotique> periodes = continuite.periodes(lire(locataire, patient, fenetre), fenetre);
        Map<String, AntimicrobienPublieVue> antimicrobiens = libelles.antimicrobiens(locataire, periodes.stream()
                .map(periode -> periode.traitement().code()).toList());
        return periodes.stream().map(periode -> new LigneTempsVue.AntibiotiqueVue(
                LibellesMappeur.antimicrobien(periode.traitement().code(), antimicrobiens), periode.traitement().voie(),
                periode.debut(), periode.fin(), periode.debordement().commenceAvant(), periode.debordement().continueApres(),
                periode.jours().stream().map(jour -> new LigneTempsVue.JourAdministreVue(jour.jour(), jour.nombre(),
                        jour.quantiteTotale(), jour.unite())).toList())).toList();
    }

    private List<JourAdministre> lire(LocataireId locataire, UUID patient, FenetreJours fenetre) {
        int marge = continuite.ecart().marge();
        PeriodeAdministrationsVue periode = new PeriodeAdministrationsVue(fenetre.du().minusDays(marge),
                fenetre.au().plusDays(marge));
        Page<ConsommationJourVue> page = administrations.parJour(locataire, patient.toString(), periode,
                new Pagination(1, Pagination.TAILLE_MAXIMALE));
        if (page.total() > LIGNES_MAXIMALES) {
            throw new LigneTempsTropVolumineuse();
        }
        List<ConsommationJourVue> lues = new ArrayList<>(page.elements());
        for (int numero = 2; numero <= page.totalPages(); numero++) {
            lues.addAll(administrations.parJour(locataire, patient.toString(), periode,
                    new Pagination(numero, Pagination.TAILLE_MAXIMALE)).elements());
        }
        return lues.stream().map(jour -> new JourAdministre(new JourAdministre.Traitement(jour.antimicrobienCode(), jour.voie()),
                jour.jour(), jour.nombre(), jour.quantiteTotale(), jour.unite())).toList();
    }
}
