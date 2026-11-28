package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Export XLSX de l'antibiogramme cumulé (Apache POI, déjà employé par MT-10 c) : une feuille, filtre automatique sur la ligne
 * d'en-têtes et volet figé (EF-06 : « s'ouvre dans Excel avec filtres ») ; comptes et % S en cellules numériques, aucune formule.
 */
@Component
public class CumulXlsxAdaptateur implements ExportAntibiogrammeCumule {

    private static final String FEUILLE = "antibiogramme";

    private final TableCumulAdaptateur table;

    public CumulXlsxAdaptateur(TableCumulAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public byte[] produire(AntibiogrammeCumuleVue antibiogramme) {
        List<String> entetes = table.entetes();
        List<List<TableCumulAdaptateur.Cellule>> lignes = table.lignes(antibiogramme);
        return octets(sortie -> {
            try (XSSFWorkbook classeur = new XSSFWorkbook()) {
                Sheet feuille = classeur.createSheet(FEUILLE);
                Row entete = feuille.createRow(0);
                for (int colonne = 0; colonne < entetes.size(); colonne++) {
                    entete.createCell(colonne).setCellValue(entetes.get(colonne));
                }
                for (int rang = 0; rang < lignes.size(); rang++) {
                    ecrire(feuille.createRow(rang + 1), lignes.get(rang));
                }
                feuille.setAutoFilter(new CellRangeAddress(0, lignes.size(), 0, entetes.size() - 1));
                feuille.createFreezePane(0, 1);
                classeur.write(sortie);
            }
        });
    }

    /** Octets écrits par l'écriture ; une erreur d'entrée-sortie devient une erreur non vérifiée. */
    public static byte[] octets(Ecriture ecriture) {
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
    public interface Ecriture {
        void ecrire(OutputStream sortie) throws IOException;
    }

    private static void ecrire(Row ligne, List<TableCumulAdaptateur.Cellule> cellules) {
        for (int colonne = 0; colonne < cellules.size(); colonne++) {
            TableCumulAdaptateur.Cellule cellule = cellules.get(colonne);
            if (cellule.nombre().isPresent()) {
                ligne.createCell(colonne).setCellValue(cellule.nombre().get().doubleValue());
            } else {
                ligne.createCell(colonne).setCellValue(cellule.texte());
            }
        }
    }
}
