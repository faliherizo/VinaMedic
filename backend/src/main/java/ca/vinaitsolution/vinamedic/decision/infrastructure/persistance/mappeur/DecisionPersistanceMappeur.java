package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Alerte;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.RegleDepistage;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.AlerteId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CleAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.CodeRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ContenuRegle;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Emission;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Motif;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Parametres;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PrioriteAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.RegleId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.StatutVersion;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TexteBilingue;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TransitionAlerte;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.TypeCritere;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.VersionRegle;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.AlerteJpa;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.RegleJpa;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.VersionRegleJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Lignes JPA ⇄ agrégats de {@code decision} ; les paramètres et arguments JSONB passent par Jackson. */
@Component
public class DecisionPersistanceMappeur {

    private static final TypeReference<Map<String, String>> TEXTES = new TypeReference<>() {
    };

    private final JsonMapper json;

    public DecisionPersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public String ecrire(Map<String, String> valeurs) {
        return json.writeValueAsString(valeurs);
    }

    public Map<String, String> lire(String texte) {
        return json.readValue(texte, TEXTES);
    }

    public RegleJpa regle(RegleDepistage regle) {
        Revision revision = regle.revision();
        return new RegleJpa(new RegleJpa.Ligne(regle.id().valeur(), regle.locataire().valeur(), regle.identite().code().valeur(),
                regle.libelles().francais(), regle.libelles().anglais().orElse(null), revision.version().numero(),
                revision.auteur().map(Acteur::sujet).orElse(null), revision.le()));
    }

    public VersionRegleJpa version(RegleDepistage regle, VersionRegle version) {
        ContenuRegle contenu = version.contenu();
        return new VersionRegleJpa(new VersionRegleJpa.Ligne(regle.locataire().valeur(), regle.id().valeur(), version.numero(),
                contenu.strategie().name(), ecrire(contenu.parametres().valeurs()), contenu.priorite(), contenu.effetDu(),
                contenu.suggestion().francais(), contenu.suggestion().anglais().orElse(null), contenu.delaiRearmementJours(),
                contenu.estActive(), version.redaction().par().sujet(), version.redaction().le(), version.statut().name(),
                version.decision().map(signature -> signature.par().sujet()).orElse(null),
                version.decision().map(Signature::le).orElse(null), version.motifRefus().orElse(null)));
    }

    public RegleDepistage regle(RegleJpa jpa, List<VersionRegleJpa> versions) {
        RegleJpa.Ligne ligne = jpa.ligne();
        return new RegleDepistage(new RegleDepistage.Identite(new RegleId(ligne.id()), new LocataireId(ligne.locataireId()),
                new CodeRegle(ligne.code())), TexteBilingue.de(ligne.libelleFr(), Optional.ofNullable(ligne.libelleEn())),
                versions.stream().map(this::version).toList(), revision(ligne.version(), ligne.modifiePar(), ligne.modifieLe()));
    }

    private VersionRegle version(VersionRegleJpa jpa) {
        VersionRegleJpa.Ligne ligne = jpa.ligne();
        ContenuRegle contenu = new ContenuRegle(TypeCritere.valueOf(ligne.strategie()), new Parametres(lire(ligne.parametres())),
                ligne.prioriteCode(), ligne.effetDu(), TexteBilingue.de(ligne.suggestionFr(), Optional.ofNullable(ligne.suggestionEn())),
                ligne.delaiRearmementJours(), ligne.estActive());
        Optional<Signature> decision = Optional.ofNullable(ligne.decidePar())
                .map(par -> new Signature(new Acteur(par), ligne.decideLe()));
        return new VersionRegle(ligne.numero(), contenu, new Signature(new Acteur(ligne.redigePar()), ligne.redigeLe()),
                StatutVersion.valueOf(ligne.statut()), decision, Optional.ofNullable(ligne.motifRefus()));
    }

    public AlerteJpa alerte(Alerte alerte) {
        Emission emission = alerte.emission();
        Alerte.Suivi suivi = alerte.suivi();
        Revision revision = alerte.revision();
        CleAlerte cle = alerte.identite().cle();
        return new AlerteJpa(new AlerteJpa.Ligne(alerte.id().valeur(), cle.locataire().valeur(), cle.patient().valeur(),
                cle.regle().valeur(), emission.versionRegle(), emission.strategie().name(), emission.nature().name(),
                emission.priorite().code(), emission.priorite().rang(), suivi.etat().name(), suivi.reporteeAu().orElse(null),
                emission.motif().code(), ecrire(emission.motif().arguments()), emission.suggestion().francais(),
                emission.suggestion().anglais().orElse(null), suivi.nouvelleDu(), suivi.closeDu().orElse(null), suivi.emiseLe(),
                suivi.constateLe(), revision.version().numero(), revision.auteur().map(Acteur::sujet).orElse(null), revision.le()));
    }

    public Alerte alerte(AlerteJpa jpa, int transitions) {
        AlerteJpa.Ligne ligne = jpa.ligne();
        Emission emission = new Emission(ligne.versionRegle(), TypeCritere.valueOf(ligne.strategie()),
                new PrioriteAlerte(ligne.prioriteCode(), ligne.prioriteRang()), new Motif(ligne.motifCode(), lire(ligne.motifArguments())),
                TexteBilingue.de(ligne.suggestionFr(), Optional.ofNullable(ligne.suggestionEn())));
        Alerte.Suivi suivi = new Alerte.Suivi(EtatAlerte.valueOf(ligne.etat()), Optional.ofNullable(ligne.reporteeAu()),
                ligne.nouvelleDu(), Optional.ofNullable(ligne.closeDu()), ligne.emiseLe(), ligne.constateLe());
        return new Alerte(new Alerte.Identite(new AlerteId(ligne.id()), new CleAlerte(new LocataireId(ligne.locataireId()),
                new PatientRef(ligne.patientId()), new RegleId(ligne.regleId()))), emission, suivi,
                new Alerte.Enregistrement(revision(ligne.version(), ligne.modifiePar(), ligne.modifieLe()), transitions));
    }

    /** Révision relue en SQL : version, sujet de l'auteur (nul pour une écriture du dépistage), instant en millisecondes. */
    public static Revision revision(Object[] ligne) {
        return revision(((Number) ligne[0]).longValue(), (String) ligne[1], Instant.ofEpochMilli(((Number) ligne[2]).longValue()));
    }

    private static Revision revision(long version, String auteur, Instant le) {
        return new Revision(new VersionAgregat(version), Optional.ofNullable(auteur).map(Acteur::new), le);
    }

    /** Clé textuelle du verrou consultatif d'une clé usager × règle. */
    public static String cle(UUID locataire, UUID patient, UUID regle) {
        return locataire + "|" + patient + "|" + regle;
    }
}
