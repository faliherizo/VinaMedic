package ca.vinaitsolution.vinamedic.consommation.infrastructure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.consommation.doublure.PortsPubliesVm07Contrat;
import ca.vinaitsolution.vinamedic.organisation.application.port.RepertoireInstallations;
import ca.vinaitsolution.vinamedic.organisation.application.vue.UniteVue;
import ca.vinaitsolution.vinamedic.parcours.application.port.PresencesUnites;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.AdministrationsAntimicrobiens;
import ca.vinaitsolution.vinamedic.pharmacie.application.port.CatalogueDdd;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.DddVue;
import ca.vinaitsolution.vinamedic.pharmacie.application.vue.PrescripteurVue;
import ca.vinaitsolution.vinamedic.support.IntegrationPostgres;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.math.BigDecimal;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Contrat des ports lus par la consommation (CA-8) contre les adaptateurs SQL et PostgreSQL réel, rôle applicatif soumis à la
 * RLS. Les faits sources sont insérés par le propriétaire, sur une connexion unique en portée « plateforme » (amorçage : une DDD
 * datée du passé n'est insérable qu'ainsi, ADR 0041) ; chaque essai a son tenant.
 */
class PortsPubliesVm07AdaptateursTest extends IntegrationPostgres implements PortsPubliesVm07Contrat {

    private static final String ATC_PAR_DEFAUT = "J01XX01";

    private final LocataireId tenant = new LocataireId(UUID.randomUUID());
    private final SingleConnectionDataSource connexion = new SingleConnectionDataSource(POSTGRES.getJdbcUrl(),
            POSTGRES.getUsername(), POSTGRES.getPassword(), true);
    private final JdbcClient proprietaire = amorcage(connexion);

    @Autowired
    private AdministrationsAntimicrobiens administrations;

    @Autowired
    private CatalogueDdd catalogue;

    @Autowired
    private PresencesUnites presences;

    @Autowired
    private RepertoireInstallations structure;

    @AfterEach
    void fermerLaConnexion() {
        connexion.destroy();
    }

    @Override
    public AdministrationsAntimicrobiens administrations() {
        return administrations;
    }

    @Override
    public CatalogueDdd catalogue() {
        return catalogue;
    }

    @Override
    public PresencesUnites presences() {
        return presences;
    }

    @Override
    public RepertoireInstallations structure() {
        return structure;
    }

    @Override
    public LocataireId tenant() {
        return tenant;
    }

    @Override
    public UUID administrer(LocataireId locataire, Administration administration) {
        UUID id = UUID.randomUUID();
        UUID antimicrobien = antimicrobienDuCode(locataire, administration.code());
        proprietaire.sql("INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, "
                        + "identifiant_source, controle, action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie, "
                        + "administree_le, jour, recue_le, prescripteur_source, prescripteur_nom) VALUES (:locataire, :id, :patient, :sejour, "
                        + "'GX-ESSAI', 'GESPHARX', :source, :source, 'AJOUT', NULL, :antimicrobien, :code, :quantite, :unite, :voie, "
                        + ":instant, :jour, now(), :prescripteur, :nom)")
                .param("locataire", locataire.valeur()).param("id", id).param("patient", administration.patient())
                .param("sejour", administration.sejour().orElse(null)).param("source", id.toString())
                .param("antimicrobien", antimicrobien).param("code", administration.code())
                .param("quantite", administration.quantite()).param("unite", administration.unite())
                .param("voie", administration.voie()).param("instant", administration.instant())
                .param("jour", administration.instant().toLocalDate())
                .param("prescripteur", administration.prescripteur().map(PrescripteurVue::identifiant).orElse(null), Types.VARCHAR)
                .param("nom", administration.prescripteur().flatMap(PrescripteurVue::nom).orElse(null), Types.VARCHAR).update();
        return id;
    }

    @Override
    public void annuler(LocataireId locataire, UUID administration) {
        clore(locataire, administration, "ANNULATION", null);
    }

    @Override
    public UUID remplacer(LocataireId locataire, UUID administration, BigDecimal quantite) {
        return clore(locataire, administration, "REMPLACEMENT", quantite);
    }

    @Override
    public void antimicrobien(LocataireId locataire, Antimicrobien antimicrobien) {
        UUID id = UUID.randomUUID();
        proprietaire.sql("INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc) "
                        + "VALUES (:locataire, :id, :code, :libelle, :abreviation, :atc)")
                .param("locataire", locataire.valeur()).param("id", id).param("code", antimicrobien.code())
                .param("libelle", antimicrobien.libelle()).param("abreviation", antimicrobien.abreviation())
                .param("atc", antimicrobien.codeAtc()).update();
        antimicrobien.ddd().forEach(ddd -> ddd(locataire, id, ddd));
    }

    @Override
    public void sejour(LocataireId locataire, Sejour sejour) {
        LocalDateTime admission = sejour.mouvements().getFirst().debut();
        LocalDateTime sortie = sejour.mouvements().stream().filter(mouvement -> !mouvement.annule())
                .filter(mouvement -> "SORTIE".equals(mouvement.nature())).map(Mouvement::debut)
                .max(Comparator.naturalOrder()).orElse(null);
        proprietaire.sql("INSERT INTO parcours.sejour (locataire_id, id, patient_id, installation_id, numero_visite, admis_le, "
                        + "sorti_le) VALUES (:locataire, :id, :patient, :installation, :visite, :admis, :sorti)")
                .param("locataire", locataire.valeur()).param("id", sejour.id()).param("patient", sejour.patient())
                .param("installation", sejour.installation()).param("visite", sejour.id().toString().substring(0, 30))
                .param("admis", admission).param("sorti", sortie).update();
        List<Mouvement> mouvements = sejour.mouvements();
        for (int rang = 0; rang < mouvements.size(); rang++) {
            mouvement(locataire, sejour.id(), rang + 1, mouvements.get(rang));
        }
    }

    @Override
    public void installation(LocataireId locataire, Installation installation) {
        proprietaire.sql("INSERT INTO organisation.installation (locataire_id, id, code, nom, active_du) "
                        + "VALUES (:locataire, :id, :code, :nom, :du)")
                .param("locataire", locataire.valeur()).param("id", installation.id()).param("code", installation.code())
                .param("nom", installation.nom()).param("du", LocalDate.of(2020, 1, 1)).update();
        installation.unites().forEach(unite -> unite(locataire, unite));
    }

    private UUID clore(LocataireId locataire, UUID administration, String action, BigDecimal quantite) {
        UUID id = UUID.randomUUID();
        proprietaire.sql("INSERT INTO pharmacie.administration (locataire_id, id, patient_id, sejour_id, connecteur, systeme_source, "
                        + "identifiant_source, controle, action, cloture_id, antimicrobien_id, antimicrobien_code, quantite, unite, voie, "
                        + "administree_le, jour, recue_le, prescripteur_source, prescripteur_nom) SELECT locataire_id, :id, patient_id, "
                        + "sejour_id, connecteur, systeme_source, identifiant_source, controle || '-C', :action, id, antimicrobien_id, "
                        + "antimicrobien_code, COALESCE(:quantite, quantite), unite, voie, administree_le, jour, now(), "
                        + "prescripteur_source, prescripteur_nom FROM pharmacie.administration "
                        + "WHERE locataire_id = :locataire AND id = :origine")
                .param("locataire", locataire.valeur()).param("id", id).param("action", action)
                .param("quantite", quantite, Types.NUMERIC).param("origine", administration).update();
        return id;
    }

    /** L'antimicrobien du code dans le tenant, créé à la première administration qui le cite. */
    private UUID antimicrobienDuCode(LocataireId locataire, String code) {
        proprietaire.sql("INSERT INTO pharmacie.antimicrobien (locataire_id, id, code, libelle_fr, abreviation, code_atc) "
                        + "VALUES (:locataire, :id, :code, :code, :code, :atc) ON CONFLICT (locataire_id, code) DO NOTHING")
                .param("locataire", locataire.valeur()).param("id", UUID.randomUUID()).param("code", code)
                .param("atc", ATC_PAR_DEFAUT).update();
        return proprietaire.sql("SELECT id FROM pharmacie.antimicrobien WHERE locataire_id = :locataire AND code = :code")
                .param("locataire", locataire.valeur()).param("code", code).query(UUID.class).single();
    }

    private void ddd(LocataireId locataire, UUID antimicrobien, DddVue ddd) {
        proprietaire.sql("INSERT INTO pharmacie.ddd_reference (locataire_id, antimicrobien_id, voie, effet_du, quantite, unite) "
                        + "VALUES (:locataire, :antimicrobien, :voie, :effet, :quantite, :unite)")
                .param("locataire", locataire.valeur()).param("antimicrobien", antimicrobien).param("voie", ddd.voie())
                .param("effet", ddd.effetDu()).param("quantite", ddd.quantite()).param("unite", ddd.unite()).update();
    }

    private void mouvement(LocataireId locataire, UUID sejour, int rang, Mouvement mouvement) {
        proprietaire.sql("INSERT INTO parcours.mouvement (locataire_id, sejour_id, rang, unite_id, debut, nature, annule_le) "
                        + "VALUES (:locataire, :sejour, :rang, :unite, :debut, :nature, :annule)")
                .param("locataire", locataire.valeur()).param("sejour", sejour).param("rang", rang)
                .param("unite", mouvement.unite()).param("debut", mouvement.debut()).param("nature", mouvement.nature())
                .param("annule", mouvement.annule() ? mouvement.debut().plusHours(1) : null).update();
    }

    private void unite(LocataireId locataire, UniteVue unite) {
        proprietaire.sql("INSERT INTO organisation.unite (locataire_id, id, installation_id, code, nom) "
                        + "VALUES (:locataire, :id, :installation, :code, :nom)")
                .param("locataire", locataire.valeur()).param("id", unite.id()).param("installation", unite.installationId())
                .param("code", unite.code()).param("nom", unite.nom()).update();
    }

    /** Connexion unique du propriétaire, en portée « plateforme » pour toute sa durée (amorçage, ADR 0017). */
    private static JdbcClient amorcage(SingleConnectionDataSource connexion) {
        JdbcClient client = JdbcClient.create(connexion);
        client.sql("SELECT set_config('app.portee', 'plateforme', false)").query().singleRow();
        return client;
    }
}
