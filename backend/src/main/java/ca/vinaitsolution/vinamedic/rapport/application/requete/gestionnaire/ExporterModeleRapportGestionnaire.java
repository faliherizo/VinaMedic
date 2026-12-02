package ca.vinaitsolution.vinamedic.rapport.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExecuterRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.requete.ExporterModeleRapportRequete;
import ca.vinaitsolution.vinamedic.rapport.application.validator.SaisieRapportValidator;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.domaine.entite.ModeleRapport;
import ca.vinaitsolution.vinamedic.rapport.domaine.port.ModeleRapportRepository;

import java.util.Map;
import java.util.Optional;

/**
 * Exporte un rapport préconfiguré (EF-05, EF-06 ; VM-15b) : ses critères enregistrés, sa période — fixe ou glissante — résolue par le
 * serveur au jour de l'export, comme à l'exécution ; le poste n'envoie que le modèle et le format. Vide : modèle introuvable.
 */
public class ExporterModeleRapportGestionnaire {

    private static final SaisieRapportValidator.Saisie SANS_SAISIE = new SaisieRapportValidator.Saisie("", Map.of(), Optional.empty(),
            Optional.empty(), Optional.empty(), Optional.empty());

    private final ModeleRapportRepository modeles;
    private final ExporterRapportGestionnaire exportation;

    public ExporterModeleRapportGestionnaire(ModeleRapportRepository modeles, ExporterRapportGestionnaire exportation) {
        this.modeles = modeles;
        this.exportation = exportation;
    }

    @LectureComposeeBornee(borne = "celles du rapport ad hoc : période ≤ 366 jours, ≤ 2 000 lignes (ADR 0055)")
    public Optional<FichierRapportVue> traiter(ExporterModeleRapportRequete requete) {
        ExportRapport format = exportation.format(requete.format());
        return modeles.parId(requete.locataire(), requete.id()).map(modele -> {
            ModeleRapport.Definition definition = modele.definition();
            return exportation.exporter(format, new ExecuterRapportRequete(requete.locataire(), SANS_SAISIE, requete.langue()),
                    definition.criteres(), definition.periode());
        });
    }
}
