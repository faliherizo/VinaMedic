package ca.vinaitsolution.vinamedic.configuration.api.controller;

import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.configuration.api.dto.ComplementAideReponse;
import ca.vinaitsolution.vinamedic.configuration.api.mappeur.ComplementAideMappeur;
import ca.vinaitsolution.vinamedic.configuration.application.requete.LireComplementAideRequete;
import ca.vinaitsolution.vinamedic.configuration.application.requete.ListerComplementsAideRequete;
import ca.vinaitsolution.vinamedic.configuration.application.requete.gestionnaire.LireComplementAideGestionnaire;
import ca.vinaitsolution.vinamedic.configuration.application.requete.gestionnaire.ListerComplementsAideGestionnaire;
import ca.vinaitsolution.vinamedic.configuration.domaine.exception.ComplementAideIntrouvable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Compléments d'aide par écran (MT-11, règle 8) : lecture pour toute session du tenant, liste pour l'administration. */
@RestController
@RequestMapping(ComplementAideController.CHEMIN)
public class ComplementAideController {

    static final String CHEMIN = "/api/v1/configuration/aides";

    private final ContexteLocataire contexte;
    private final LireComplementAideGestionnaire lecture;
    private final ListerComplementsAideGestionnaire liste;

    public ComplementAideController(ContexteLocataire contexte, LireComplementAideGestionnaire lecture, ListerComplementsAideGestionnaire liste) {
        this.contexte = contexte;
        this.lecture = lecture;
        this.liste = liste;
    }

    @GetMapping
    public List<ComplementAideReponse> lister() {
        return liste.traiter(new ListerComplementsAideRequete(contexte.locataireId())).stream()
                .map(ComplementAideMappeur::reponse).toList();
    }

    @GetMapping("/{cle}")
    public ComplementAideReponse lire(@PathVariable String cle) {
        return lecture.traiter(new LireComplementAideRequete(contexte.locataireId(), cle)).map(ComplementAideMappeur::reponse)
                .orElseThrow(ComplementAideIntrouvable::new);
    }
}
