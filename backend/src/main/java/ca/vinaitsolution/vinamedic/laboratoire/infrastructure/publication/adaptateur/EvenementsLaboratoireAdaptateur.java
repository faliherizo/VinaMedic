package ca.vinaitsolution.vinamedic.laboratoire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.laboratoire.application.port.EvenementsLaboratoire;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.CompterEvenementsRequete;
import ca.vinaitsolution.vinamedic.laboratoire.application.requete.gestionnaire.CompterEvenementsGestionnaire;
import ca.vinaitsolution.vinamedic.laboratoire.application.vue.ComptesEvenementsVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Événements publiés au module {@code rapport} (VM-16b) : délègue au compte du laboratoire. */
@Component
public class EvenementsLaboratoireAdaptateur implements EvenementsLaboratoire {

    private final CompterEvenementsGestionnaire compte;

    public EvenementsLaboratoireAdaptateur(CompterEvenementsGestionnaire compte) {
        this.compte = compte;
    }

    @Override
    public ComptesEvenementsVue compter(LocataireId locataire, LocalDate du, LocalDate au, Criteres criteres) {
        return compte.traiter(new CompterEvenementsRequete(locataire, du, au, criteres));
    }
}
