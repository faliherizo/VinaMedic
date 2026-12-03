package ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.intervention.application.port.DisponibiliteSignature;
import ca.vinaitsolution.vinamedic.intervention.application.port.ScellementNotes;
import ca.vinaitsolution.vinamedic.intervention.domaine.port.ParametresNotesRepository;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.Scelle;
import ca.vinaitsolution.vinamedic.intervention.domaine.valeur.StrategieSignature;
import ca.vinaitsolution.vinamedic.intervention.infrastructure.signature.ScelleurNotes;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Registre des scelleurs (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : une nouvelle signature est scellée par le scelleur de la stratégie
 * courante du tenant ; une vérification suit le scelleur qui reconnaît le scellé (son algorithme), jamais la stratégie courante — une
 * note signée sous une stratégie se vérifie sous cette stratégie (R-10). Un scellé qu'aucun scelleur ne reconnaît n'est pas intègre.
 */
public final class ScellementParStrategieAdaptateur implements ScellementNotes, DisponibiliteSignature {

    private final Map<StrategieSignature, ScelleurNotes> scelleurs;
    private final ParametresNotesRepository parametres;

    public ScellementParStrategieAdaptateur(List<ScelleurNotes> scelleurs, ParametresNotesRepository parametres) {
        this.scelleurs = scelleurs.stream().collect(Collectors.toUnmodifiableMap(ScelleurNotes::strategie, Function.identity()));
        this.parametres = parametres;
    }

    @Override
    public Scelle sceller(LocataireId locataire, String formeCanonique) {
        return scelleur(parametres.lire(locataire).signature()).sceller(locataire, formeCanonique);
    }

    @Override
    public boolean estIntegre(LocataireId locataire, String formeCanonique, Scelle scelle) {
        return scelleurs.values().stream().filter(scelleur -> scelleur.reconnait(scelle)).findFirst()
                .map(scelleur -> scelleur.estIntegre(locataire, formeCanonique, scelle)).orElse(false);
    }

    @Override
    public void exigerDisponible(LocataireId locataire, StrategieSignature strategie) {
        scelleur(strategie).exigerDisponible(locataire);
    }

    /** Toute stratégie de l'énumération a son scelleur : une stratégie sans scelleur est une erreur de configuration. */
    private ScelleurNotes scelleur(StrategieSignature strategie) {
        return Optional.ofNullable(scelleurs.get(strategie)).orElseThrow(() -> new IllegalStateException(
                "Aucun scelleur pour la stratégie " + strategie));
    }
}
