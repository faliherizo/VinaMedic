package ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinamedic.commun.application.pagination.Page;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinamedic.commun.application.pagination.Tri;
import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinamedic.patient.application.critere.ChampTriPatient;
import ca.vinaitsolution.vinamedic.patient.application.critere.CriteresLecturePatients;
import ca.vinaitsolution.vinamedic.patient.application.port.PatientLecture;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientResumeVue;
import ca.vinaitsolution.vinamedic.patient.application.vue.PatientVue;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.PatientId;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.mappeur.PatientVueMappeur;
import ca.vinaitsolution.vinamedic.patient.infrastructure.persistance.sql.PatientLectureSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Base64;
import java.util.Optional;

/** Projections des patients, toujours restreintes au tenant ; tri par correspondance codée champ → colonne. */
@Repository
public class PatientLectureAdaptateur implements PatientLecture {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public PatientLectureAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PatientVue> consulter(LocataireId locataire, PatientId patient) {
        portee.appliquer(locataire);
        return jdbc.sql(PatientLectureSql.PATIENT)
                .param("locataire", locataire.valeur()).param("id", patient.valeur())
                .query((ligne, rang) -> PatientVueMappeur.fiche(ligne)).optional()
                .map(fiche -> PatientVueMappeur.avecIdentifiants(fiche, jdbc.sql(PatientLectureSql.IDENTIFIANTS)
                        .param("locataire", locataire.valeur()).param("patient", patient.valeur())
                        .query((ligne, rang) -> PatientVueMappeur.identifiant(ligne)).list()));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PatientResumeVue> rechercher(LocataireId locataire, CriteresLecturePatients criteres) {
        portee.appliquer(locataire);
        Pagination pagination = criteres.page().pagination();
        String filtres = filtres(criteres);
        String selection = PatientLectureSql.RECHERCHE + filtres + " ORDER BY " + ordre(criteres.page().tri())
                + PatientLectureSql.PAGINATION;
        var elements = parametrer(selection, locataire, criteres)
                .param("taille", pagination.taille()).param("decalage", pagination.decalage())
                .query((ligne, rang) -> PatientVueMappeur.resume(ligne)).list();
        long total = parametrer(PatientLectureSql.DENOMBREMENT + filtres, locataire, criteres).query(Long.class)
                .single();
        return new Page<>(elements, pagination.page(), pagination.taille(), total);
    }

    /** Seuls des fragments constants sont assemblés ; les valeurs restent des paramètres nommés. */
    static String filtres(CriteresLecturePatients criteres) {
        return PatientLectureSql.FILTRE_LOCATAIRE
                + (criteres.prefixeNomNormalise().isPresent() ? PatientLectureSql.FILTRE_NOM : "")
                + (criteres.dateNaissance().isPresent() ? PatientLectureSql.FILTRE_NAISSANCE : "")
                + (criteres.identifiant().isPresent() ? PatientLectureSql.FILTRE_IDENTIFIANT : "");
    }

    private JdbcClient.StatementSpec parametrer(String sql, LocataireId locataire, CriteresLecturePatients criteres) {
        JdbcClient.StatementSpec requete = jdbc.sql(sql).param("locataire", locataire.valeur());
        criteres.prefixeNomNormalise().ifPresent(prefixe -> requete.param("debutNom", prefixe)
                .param("finNom", borneSuperieure(prefixe)));
        criteres.dateNaissance().ifPresent(naissance -> requete.param("naissance", naissance));
        criteres.identifiant().ifPresent(identifiant -> requete.param("type", identifiant.type().valeur())
                .param("empreinte", Base64.getDecoder().decode(identifiant.empreinte().encodee())));
        return requete;
    }

    /**
     * Correspondance codée en dur champ → colonnes, identifiant en dernier pour un ordre stable entre les pages. Le nom se
     * trie avec l'opérateur de l'index (text_pattern_ops) : l'index fournit l'ordre et la lecture s'arrête à la page.
     */
    static String ordre(Tri<ChampTriPatient> tri) {
        String sens = tri.estDecroissant() ? " DESC" : " ASC";
        String colonnes = switch (tri.champ()) {
            case NOM -> "p.nom_normalise USING " + (tri.estDecroissant() ? "~>~" : "~<~") + ", p.prenom" + sens;
            case DATE_NAISSANCE -> "p.date_naissance" + sens;
        };
        return colonnes + ", p.id" + sens;
    }

    /** Plus petite chaîne supérieure à toutes celles qui commencent par le préfixe : dernier caractère incrémenté. */
    static String borneSuperieure(String prefixe) {
        int dernier = prefixe.length() - 1;
        return prefixe.substring(0, dernier) + (char) (prefixe.charAt(dernier) + 1);
    }
}
