package ca.vinaitsolution.vinamedic.consommation.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.application.port.ConsommationAntimicrobiens;
import ca.vinaitsolution.vinamedic.consommation.application.requete.CalculerConsommationRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.LireAntibiotiquesInfectionRequete;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.CalculerConsommationGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.requete.gestionnaire.LireAntibiotiquesInfectionGestionnaire;
import ca.vinaitsolution.vinamedic.consommation.application.vue.AntibiotiquesInfectionVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.ConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.CriteresConsommationVue;
import ca.vinaitsolution.vinamedic.consommation.application.vue.FenetreInfectionVue;
import org.springframework.stereotype.Component;

import java.util.Optional;

/** Port publié aux modules rapport et decision : le même calcul que l'écran, sans pagination. */
@Component
public class ConsommationAntimicrobiensAdaptateur implements ConsommationAntimicrobiens {

    private final CalculerConsommationGestionnaire calcul;
    private final LireAntibiotiquesInfectionGestionnaire antibiotiques;

    public ConsommationAntimicrobiensAdaptateur(CalculerConsommationGestionnaire calcul,
                                                LireAntibiotiquesInfectionGestionnaire antibiotiques) {
        this.calcul = calcul;
        this.antibiotiques = antibiotiques;
    }

    @Override
    public ConsommationVue calculer(LocataireId locataire, CriteresConsommationVue criteres) {
        return calcul.traiter(new CalculerConsommationRequete(locataire, criteres));
    }

    @Override
    public Optional<AntibiotiquesInfectionVue> autourDeLEpisode(LocataireId locataire, String patientId,
                                                                FenetreInfectionVue fenetre) {
        return antibiotiques.traiter(new LireAntibiotiquesInfectionRequete(locataire, patientId, fenetre));
    }
}
