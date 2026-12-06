package ca.vinaitsolution.vinamedic.parcours.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.parcours.application.port.SejoursEnCours;
import ca.vinaitsolution.vinamedic.parcours.application.requete.gestionnaire.TraductionCliniqueGestionnaire;
import ca.vinaitsolution.vinamedic.parcours.application.vue.CliniqueVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.LotSejoursEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourEnCoursVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.SejourListeVue;
import ca.vinaitsolution.vinamedic.parcours.application.vue.UsagersEnSejourVue;
import ca.vinaitsolution.vinamedic.parcours.infrastructure.persistance.sql.SejoursEnCoursSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Port publié des séjours en cours (VM-09) en SQL ({@code JdbcClient}), dans la portée du tenant ; spécialité et motif traduits à la
 * lecture par les catalogues désignés (ADR 0027). Un identifiant mal formé ne désigne rien ; une limite hors bornes est une erreur
 * de programmation de l'appelant.
 */
@Component
public class SejoursEnCoursAdaptateur implements SejoursEnCours {

    private static final Pattern UUID_TEXTE = Pattern.compile(
            "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");
    private static final Pattern CODE = Pattern.compile("[A-Za-z0-9._-]{1,20}");

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;
    private final TraductionCliniqueGestionnaire traduction;

    public SejoursEnCoursAdaptateur(JdbcClient jdbc, PorteeLocataire portee, TraductionCliniqueGestionnaire traduction) {
        this.jdbc = jdbc;
        this.portee = portee;
        this.traduction = traduction;
    }

    @Override
    @Transactional(readOnly = true)
    public LotSejoursEnCoursVue dansLUnite(LocataireId locataire, String uniteId, int limite) {
        verifier(limite);
        if (!estUnUuid(uniteId)) {
            return new LotSejoursEnCoursVue(List.of(), false);
        }
        return lot(locataire, SejoursEnCoursSql.DANS_L_UNITE, Map.entry("unite", UUID.fromString(uniteId)), limite);
    }

    /** Une seule requête pour toutes les unités, qui ne lit que l'identifiant de l'usager (ni contexte clinique, ni traduction). */
    @Override
    @Transactional(readOnly = true)
    public UsagersEnSejourVue usagersDansLesUnites(LocataireId locataire, Set<String> unites, int limite) {
        verifier(limite);
        String valides = unites.stream().filter(SejoursEnCoursAdaptateur::estUnUuid).sorted().collect(Collectors.joining(","));
        if (valides.isEmpty()) {
            return UsagersEnSejourVue.AUCUN;
        }
        portee.appliquer(locataire);
        List<UUID> patients = jdbc.sql(SejoursEnCoursSql.USAGERS_DANS_LES_UNITES).param("locataire", locataire.valeur())
                .param("unites", valides).param("limite", limite + 1).query(UUID.class).list();
        return new UsagersEnSejourVue(Set.copyOf(patients.subList(0, Math.min(limite, patients.size()))), patients.size() > limite);
    }

    @Override
    @Transactional(readOnly = true)
    public LotSejoursEnCoursVue deLaSpecialite(LocataireId locataire, String specialiteCode, int limite) {
        verifier(limite);
        if (specialiteCode == null || !CODE.matcher(specialiteCode).matches()) {
            return new LotSejoursEnCoursVue(List.of(), false);
        }
        return lot(locataire, SejoursEnCoursSql.DE_LA_SPECIALITE, Map.entry("specialite", specialiteCode), limite);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<SejourEnCoursVue> derniersDe(LocataireId locataire, Set<String> patients) {
        if (patients.size() > LIMITE_MAXIMALE) {
            throw new IllegalArgumentException("trop d'usagers");
        }
        String valides = patients.stream().filter(SejoursEnCoursAdaptateur::estUnUuid).sorted().collect(Collectors.joining(","));
        if (valides.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        UnaryOperator<CliniqueVue> traducteur = traduction.traducteur(locataire);
        return jdbc.sql(SejoursEnCoursSql.DERNIERS).param("locataire", locataire.valeur()).param("patients", valides)
                .query((ligne, rang) -> sejour(ligne, traducteur)).list();
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<CliniqueVue.CodeVue> specialitesEnCours(LocataireId locataire) {
        portee.appliquer(locataire);
        UnaryOperator<CliniqueVue.CodeVue> traducteur = traduction.specialites(locataire);
        return jdbc.sql(SejoursEnCoursSql.SPECIALITES).param("locataire", locataire.valeur()).param("limite", ReferentielBorne.MAXIMUM)
                .query((ligne, rang) -> traducteur.apply(new CliniqueVue.CodeVue(texte(ligne, "specialite_systeme"),
                        ligne.getString("specialite_code"), Map.of()))).list();
    }

    private LotSejoursEnCoursVue lot(LocataireId locataire, String sql, Map.Entry<String, Object> filtre, int limite) {
        portee.appliquer(locataire);
        UnaryOperator<CliniqueVue> traducteur = traduction.traducteur(locataire);
        List<SejourEnCoursVue> sejours = jdbc.sql(sql).param("locataire", locataire.valeur()).param(filtre.getKey(), filtre.getValue())
                .param("limite", limite + 1).query((ligne, rang) -> sejour(ligne, traducteur)).list();
        return sejours.size() > limite ? new LotSejoursEnCoursVue(sejours.subList(0, limite), true)
                : new LotSejoursEnCoursVue(sejours, false);
    }

    private static SejourEnCoursVue sejour(ResultSet ligne, UnaryOperator<CliniqueVue> traducteur) throws SQLException {
        CliniqueVue clinique = traducteur.apply(new CliniqueVue(medecin(ligne), code(ligne, "specialite"), code(ligne, "raison"),
                Optional.empty()));
        Integer age = ligne.getObject("age_admission", Integer.class);
        SejourListeVue.ProfilVue profil = new SejourListeVue.ProfilVue(Optional.ofNullable(ligne.getString("sexe_code")),
                Optional.ofNullable(age));
        return new SejourEnCoursVue(ligne.getObject("id", UUID.class), ligne.getObject("patient_id", UUID.class),
                ligne.getObject("installation_id", UUID.class),
                new SejourEnCoursVue.Localisation(Optional.ofNullable(ligne.getObject("unite_id", UUID.class)),
                        horodatage(ligne, "depuis")),
                new SejourEnCoursVue.Periode(horodatage(ligne, "admis_le").orElseThrow(), horodatage(ligne, "sorti_le")),
                new SejourEnCoursVue.Clinique(clinique.medecinTraitant(), clinique.specialite(), clinique.raisonAdmission(), profil));
    }

    private static Optional<CliniqueVue.MedecinVue> medecin(ResultSet ligne) throws SQLException {
        String code = ligne.getString("medecin_code");
        return code == null ? Optional.empty() : Optional.of(new CliniqueVue.MedecinVue(code, texte(ligne, "medecin_nom")));
    }

    private static Optional<CliniqueVue.CodeVue> code(ResultSet ligne, String prefixe) throws SQLException {
        String code = ligne.getString(prefixe + "_code");
        return code == null ? Optional.empty()
                : Optional.of(new CliniqueVue.CodeVue(texte(ligne, prefixe + "_systeme"), code, Map.of()));
    }

    private static String texte(ResultSet ligne, String colonne) throws SQLException {
        return Optional.ofNullable(ligne.getString(colonne)).orElse("");
    }

    private static Optional<LocalDateTime> horodatage(ResultSet ligne, String colonne) throws SQLException {
        return Optional.ofNullable(ligne.getTimestamp(colonne)).map(Timestamp::toLocalDateTime);
    }

    private static boolean estUnUuid(String texte) {
        return texte != null && UUID_TEXTE.matcher(texte).matches();
    }

    private static void verifier(int limite) {
        if (limite < 1 || limite > LIMITE_MAXIMALE) {
            throw new IllegalArgumentException("limite hors bornes");
        }
    }
}
