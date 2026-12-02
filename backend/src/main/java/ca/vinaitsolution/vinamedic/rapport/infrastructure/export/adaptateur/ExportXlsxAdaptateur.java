package ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EcritureFichier;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EntetesRapport;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;

/** Classeur d'un rapport (EF-06) : en-tête en gras et figé, filtre automatique, mesures en nombres (calculables dans Excel). */
@Component
public class ExportXlsxAdaptateur implements ExportRapport {

    private final MessageSource messages;

    public ExportXlsxAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
        byte[] octets = EcritureFichier.octets(sortie -> {
            try (XSSFWorkbook classeur = new XSSFWorkbook()) {
                remplir(classeur, tableau, entete);
                classeur.write(sortie);
            }
        });
        return new FichierRapportVue(EntetesRapport.nom(entete, "xlsx"), "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                octets);
    }

    private void remplir(XSSFWorkbook classeur, TableauRapportVue tableau, Entete entete) {
        Sheet feuille = classeur.createSheet(WorkbookUtil.createSafeSheetName(EntetesRapport.titre(messages, entete)));
        enTete(classeur, feuille, EntetesRapport.colonnes(messages, tableau, entete.langue()));
        for (int rang = 0; rang < tableau.lignes().size(); rang++) {
            Row rangee = feuille.createRow(rang + 1);
            List<String> ligne = tableau.lignes().get(rang);
            for (int colonne = 0; colonne < ligne.size(); colonne++) {
                cellule(rangee.createCell(colonne), ligne.get(colonne), tableau.colonnes().get(colonne).nature());
            }
        }
        feuille.createFreezePane(0, 1);
        feuille.setAutoFilter(new CellRangeAddress(0, Math.max(tableau.lignes().size(), 1), 0, tableau.colonnes().size() - 1));
    }

    private static void enTete(XSSFWorkbook classeur, Sheet feuille, List<String> colonnes) {
        CellStyle gras = classeur.createCellStyle();
        Font police = classeur.createFont();
        police.setBold(true);
        gras.setFont(police);
        Row rangee = feuille.createRow(0);
        for (int colonne = 0; colonne < colonnes.size(); colonne++) {
            Cell cellule = rangee.createCell(colonne);
            cellule.setCellValue(colonnes.get(colonne));
            cellule.setCellStyle(gras);
        }
    }

    private static void cellule(Cell cellule, String valeur, TableauRapportVue.Nature nature) {
        if (nature == TableauRapportVue.Nature.NOMBRE && !valeur.isEmpty()) {
            cellule.setCellValue(Double.parseDouble(valeur));
            return;
        }
        cellule.setCellValue(valeur);
    }
}
