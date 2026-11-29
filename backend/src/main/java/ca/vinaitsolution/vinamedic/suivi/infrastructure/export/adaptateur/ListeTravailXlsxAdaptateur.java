package ca.vinaitsolution.vinamedic.suivi.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.suivi.application.port.ExportListeTravail;
import ca.vinaitsolution.vinamedic.suivi.application.vue.UsagerListeVue;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Export XLSX d'une liste de travail (EF-17 « exporter vers Excel », Apache POI) : une feuille, en-têtes traduits dans la langue de
 * la requête ({@code messages*.properties}), filtre automatique et volet figé ; durée, âge et nombres en cellules numériques ; tout le
 * reste en texte, jamais en formule (une annotation « =… » reste du texte). Ni nom ni identifiant de l'usager.
 */
@Component
public class ListeTravailXlsxAdaptateur implements ExportListeTravail {

    static final List<String> COLONNES = List.of("usager", "origine", "unite", "dans-l-unite-depuis", "admission", "sortie",
            "duree-jours", "specialite", "medecin", "motif", "sexe", "age", "alertes-ouvertes", "nouvelles-du-jour", "priorite",
            "responsable", "annotation");
    private static final String PREFIXE = "suivi.liste-travail.export.";

    private final MessageSource messages;

    public ListeTravailXlsxAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public byte[] produire(String nomListe, List<UsagerListeVue> usagers) {
        return octets(sortie -> ecrire(usagers, sortie));
    }

    /** Octets écrits par l'écriture ; une erreur d'entrée-sortie devient une erreur non vérifiée. */
    static byte[] octets(Ecriture ecriture) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            ecriture.ecrire(sortie);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
        return sortie.toByteArray();
    }

    /** Écriture d'un classeur dans un flux. */
    @FunctionalInterface
    interface Ecriture {
        void ecrire(java.io.OutputStream sortie) throws IOException;
    }

    private void ecrire(List<UsagerListeVue> usagers, java.io.OutputStream sortie) throws IOException {
        try (XSSFWorkbook classeur = new XSSFWorkbook()) {
            Sheet feuille = classeur.createSheet(messages.getMessage(PREFIXE + "feuille", null, LocaleContextHolder.getLocale()));
            Row entete = feuille.createRow(0);
            for (int colonne = 0; colonne < COLONNES.size(); colonne++) {
                entete.createCell(colonne).setCellValue(messages.getMessage(PREFIXE + COLONNES.get(colonne), null,
                        LocaleContextHolder.getLocale()));
            }
            for (int rang = 0; rang < usagers.size(); rang++) {
                ecrire(feuille.createRow(rang + 1), cellules(usagers.get(rang)));
            }
            feuille.setAutoFilter(new CellRangeAddress(0, usagers.size(), 0, COLONNES.size() - 1));
            feuille.createFreezePane(0, 1);
            classeur.write(sortie);
        }
    }

    /** Valeurs d'une ligne, dans l'ordre des colonnes : un nombre, un texte, ou rien. */
    static List<Object> cellules(UsagerListeVue usager) {
        Optional<UsagerListeVue.SejourVue> sejour = usager.sejour();
        Optional<UsagerListeVue.Clinique> clinique = sejour.map(UsagerListeVue.SejourVue::clinique);
        UsagerListeVue.AlertesVue alertes = usager.alertes();
        return List.of(usager.patientId().toString(), usager.origine(),
                texte(sejour.flatMap(vue -> vue.lieu().uniteId()).map(Object::toString)),
                texte(sejour.flatMap(vue -> vue.lieu().depuis()).map(LocalDateTime::toString)),
                texte(sejour.map(vue -> vue.periode().admisLe().toString())),
                texte(sejour.flatMap(vue -> vue.periode().sortiLe()).map(LocalDateTime::toString)),
                nombre(sejour.map(vue -> vue.periode().dureeJours())),
                texte(clinique.flatMap(UsagerListeVue.Clinique::specialite).map(ListeTravailXlsxAdaptateur::libelle)),
                texte(clinique.flatMap(UsagerListeVue.Clinique::medecin).map(medecin -> medecin.nom().isBlank() ? medecin.code()
                        : medecin.nom())),
                texte(clinique.flatMap(UsagerListeVue.Clinique::motif).map(ListeTravailXlsxAdaptateur::libelle)),
                texte(clinique.flatMap(UsagerListeVue.Clinique::sexe)), nombre(clinique.flatMap(UsagerListeVue.Clinique::age)),
                alertes.ouvertes(), alertes.nouvellesDuJour(), texte(alertes.prioriteCode()),
                texte(usager.suivi().flatMap(UsagerListeVue.SuiviVue::responsable)),
                texte(usager.entree().flatMap(UsagerListeVue.EntreeVue::annotation)));
    }

    private static String libelle(UsagerListeVue.CodeVue code) {
        Map<String, String> libelles = code.libelles();
        return Optional.ofNullable(libelles.get(LocaleContextHolder.getLocale().toLanguageTag()))
                .or(() -> Optional.ofNullable(libelles.get("fr-CA"))).orElse(code.code());
    }

    private static String texte(Optional<String> valeur) {
        return valeur.orElse("");
    }

    private static Object nombre(Optional<? extends Number> valeur) {
        return valeur.<Object>map(Function.identity()).orElse("");
    }

    private static void ecrire(Row ligne, List<Object> cellules) {
        for (int colonne = 0; colonne < cellules.size(); colonne++) {
            Object valeur = cellules.get(colonne);
            if (valeur instanceof Number nombre) {
                ligne.createCell(colonne).setCellValue(nombre.doubleValue());
            } else {
                ligne.createCell(colonne).setCellValue((String) valeur);
            }
        }
    }
}
