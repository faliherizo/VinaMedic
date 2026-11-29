package ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinamedic.decision.application.vue.ChirurgieVue;
import ca.vinaitsolution.vinamedic.decision.domaine.entite.Chirurgie;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.ChirurgieId;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.PatientRef;
import ca.vinaitsolution.vinamedic.decision.domaine.valeur.Signature;
import ca.vinaitsolution.vinamedic.decision.infrastructure.persistance.jpa.ChirurgieJpa;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Cas chirurgical ↔ ligne JPA, et ligne SQL → vue (CQRS). */
public final class ProphylaxiePersistanceMappeur {

    private ProphylaxiePersistanceMappeur() {
    }

    public static ChirurgieJpa ligne(Chirurgie chirurgie) {
        Chirurgie.Faits faits = chirurgie.faits();
        Optional<Chirurgie.Annulation> annulation = chirurgie.annulation();
        Revision revision = chirurgie.revision();
        return new ChirurgieJpa(new ChirurgieJpa.Ligne(chirurgie.id().valeur(), chirurgie.locataire().valeur(),
                new ChirurgieJpa.Faits(chirurgie.identite().patient().valeur(), faits.typeChirurgie(), faits.incisionLe(),
                        faits.finLe(), faits.source()),
                new ChirurgieJpa.Suivi(chirurgie.saisie().par().sujet(), chirurgie.saisie().le(),
                        annulation.map(a -> a.signature().le()).orElse(null),
                        annulation.map(a -> a.signature().par().sujet()).orElse(null),
                        annulation.map(Chirurgie.Annulation::motif).orElse(null), revision.version().numero(),
                        revision.auteur().map(Acteur::sujet).orElse(null), revision.le())));
    }

    public static Chirurgie chirurgie(ChirurgieJpa entite) {
        ChirurgieJpa.Ligne ligne = entite.ligne();
        ChirurgieJpa.Faits faits = ligne.faits();
        ChirurgieJpa.Suivi suivi = ligne.suivi();
        Optional<Chirurgie.Annulation> annulation = Optional.ofNullable(suivi.annuleeLe()).map(le -> new Chirurgie.Annulation(
                new Signature(new Acteur(suivi.annuleePar()), le), suivi.motifAnnulation()));
        return new Chirurgie(new Chirurgie.Identite(new ChirurgieId(ligne.id()), new LocataireId(ligne.locataireId()),
                new PatientRef(faits.patientId())), new Chirurgie.Faits(faits.typeCode(), faits.incisionLe(), faits.finLe(),
                faits.source()), new Chirurgie.Enregistrement(new Signature(new Acteur(suivi.saisiePar()), suivi.saisieLe()),
                annulation, new Revision(new VersionAgregat(suivi.version()), Optional.ofNullable(suivi.modifiePar())
                        .map(Acteur::new), suivi.modifieLe())));
    }

    public static ChirurgieVue vue(ResultSet ligne) throws SQLException {
        return new ChirurgieVue(ligne.getObject("id", UUID.class), ligne.getObject("patient_id", UUID.class),
                ligne.getString("type_code"), Map.of(), ligne.getTimestamp("incision_le").toLocalDateTime(),
                ligne.getTimestamp("fin_le").toLocalDateTime(), ligne.getString("source"),
                Optional.ofNullable(ligne.getString("saisie_par")), ligne.getTimestamp("saisie_le").toInstant(),
                Optional.ofNullable(ligne.getTimestamp("annulee_le")).map(Timestamp::toInstant),
                Optional.ofNullable(ligne.getString("motif_annulation")), ligne.getLong("version"));
    }

    public static Revision revision(long version, String auteur, long epochMillis) {
        return new Revision(new VersionAgregat(version), Optional.ofNullable(auteur).map(Acteur::new),
                Instant.ofEpochMilli(epochMillis));
    }
}
