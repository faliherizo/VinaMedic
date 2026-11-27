package ca.vinaitsolution.vinamedic.parcours.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.RepertoireSejours;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourRefVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.depot.SejourDepot;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.jpa.SejourJpa;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/** Implémente le port publié dans la portée du tenant (Spring Data JPA, ADR 0009). */
@Component
public class RepertoireSejoursAdaptateur implements RepertoireSejours {

    private final SejourDepot depot;
    private final PorteeLocataire portee;

    public RepertoireSejoursAdaptateur(SejourDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SejourRefVue> parNumero(LocataireId locataire, String installationId, String numeroVisite) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndInstallationIdAndNumeroVisite(locataire.valeur(), UUID.fromString(installationId),
                numeroVisite).map(RepertoireSejoursAdaptateur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SejourRefVue> parId(LocataireId locataire, String sejourId) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), UUID.fromString(sejourId)).map(RepertoireSejoursAdaptateur::vue);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SejourRefVue> enCoursLe(LocataireId locataire, String patientId, LocalDateTime moment) {
        portee.appliquer(locataire);
        return depot.enCoursLe(locataire.valeur(), UUID.fromString(patientId), moment).map(RepertoireSejoursAdaptateur::vue);
    }

    private static SejourRefVue vue(SejourJpa sejour) {
        return new SejourRefVue(sejour.id(), sejour.patientId(), sejour.installationId(), sejour.admisLe());
    }
}
