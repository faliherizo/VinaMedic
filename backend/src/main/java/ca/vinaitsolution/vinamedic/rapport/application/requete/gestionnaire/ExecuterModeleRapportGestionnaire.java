package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterModeleRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;

import java.util.Map;
import java.util.Optional;

/**
 * Exécute un rapport préconfiguré (EF-05) : ses critères enregistrés, sa période résolue au jour de l'exécution (fixe ou glissante).
 * Vide : modèle introuvable dans le tenant.
 */
public class ExecuterModeleRapportGestionnaire {

    private static final SaisieRapportValidator.Saisie SANS_SAISIE = new SaisieRapportValidator.Saisie("", Map.of(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());

    private final ModeleRapportRepository modeles;
    private final ExecuterRapportGestionnaire execution;

    public ExecuterModeleRapportGestionnaire(ModeleRapportRepository modeles, ExecuterRapportGestionnaire execution) {
        this.modeles = modeles;
        this.execution = execution;
    }

    @LectureComposeeBornee(borne = "celles du rapport ad hoc : période ≤ 366 jours, ≤ 2 000 lignes (ADR 0055)")
    public Optional<TableauRapportVue> traiter(ExecuterModeleRapportRequete requete) {
        return modeles.parId(requete.locataire(), requete.id()).map(modele -> {
            ModeleRapport.Definition definition = modele.definition();
            return execution.produire(new ExecuterRapportRequete(requete.locataire(), SANS_SAISIE, requete.langue()), definition.criteres(),
                    definition.periode());
        });
    }
}
