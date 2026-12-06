package ca.vinaitsolution.vinamedic.identite.api.controller;

import ca.vinaitsolution.vinamedic.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinamedic.identite.api.dto.EntreeJournalAccesReponse;
import ca.vinaitsolution.vinamedic.identite.api.dto.JournalAccesDemande;
import ca.vinaitsolution.vinamedic.identite.api.dto.VerificationJournalAccesReponse;
import ca.vinaitsolution.vinamedic.identite.api.mappeur.AnnuaireMappeur;
import ca.vinaitsolution.vinamedic.identite.api.traducteur.JournalAccesTraducteur;
import ca.vinaitsolution.vinamedic.identite.application.requete.ListerJournalAccesRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.VerifierJournalAccesRequete;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.ListerJournalAccesGestionnaire;
import ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire.VerifierJournalAccesGestionnaire;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.Objects;

/** Journal des accès du tenant (10_securite §4, ADR 0045), filtré, du plus récent au plus ancien ; intégrité de sa chaîne (VM-21). */
@RestController
@RequestMapping(RoleController.ACCES + "/journal-acces")
public class JournalAccesController {

    private final ContexteLocataire contexte;
    private final ListerJournalAccesGestionnaire liste;
    private final VerifierJournalAccesGestionnaire verification;
    private final Clock horloge;

    public JournalAccesController(ContexteLocataire contexte, ListerJournalAccesGestionnaire liste,
                                  VerifierJournalAccesGestionnaire verification, Clock horloge) {
        this.contexte = contexte;
        this.liste = liste;
        this.verification = verification;
        this.horloge = horloge;
    }

    @GetMapping
    public PageReponse<EntreeJournalAccesReponse> lister(@ParameterObject @ModelAttribute JournalAccesDemande demande) {
        Pagination pagination = new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT));
        return AnnuaireMappeur.journal(liste.traiter(new ListerJournalAccesRequete(contexte.locataireId(),
                JournalAccesTraducteur.criteres(demande, horloge.getZone()), pagination)));
    }

    @GetMapping("/verification")
    public VerificationJournalAccesReponse verifier() {
        return AnnuaireMappeur.verification(verification.traiter(new VerifierJournalAccesRequete(contexte.locataireId())));
    }
}
