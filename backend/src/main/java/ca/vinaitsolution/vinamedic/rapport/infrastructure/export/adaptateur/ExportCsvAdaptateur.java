package ca.vinaitsolution.vinamedic.rapport.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.FichierRapportVue;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import ca.vinaitsolution.vinamedic.rapport.infrastructure.export.EntetesRapport;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * CSV d'un rapport (EF-06) : UTF-8 avec marque d'ordre (Excel), séparateur « ; », guillemets doublés ; une cellule qui commencerait
 * par =, +, -, @ est préfixée d'une apostrophe (injection de formule, OWASP).
 */
@Component
public class ExportCsvAdaptateur implements ExportRapport {

    private static final String BOM = "\uFEFF";

    private final MessageSource messages;

    public ExportCsvAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public FichierRapportVue exporter(TableauRapportVue tableau, Entete entete) {
        String texte = Stream.concat(Stream.of(EntetesRapport.colonnes(messages, tableau, entete.langue())), tableau.lignes().stream())
                .map(ExportCsvAdaptateur::ligne).collect(Collectors.joining("\r\n", BOM, "\r\n"));
        return new FichierRapportVue(EntetesRapport.nom(entete, "csv"), "text/csv;charset=UTF-8", texte.getBytes(StandardCharsets.UTF_8));
    }

    private static String ligne(List<String> cellules) {
        return cellules.stream().map(ExportCsvAdaptateur::cellule).collect(Collectors.joining(";"));
    }

    static String cellule(String valeur) {
        String neutralisee = !valeur.isEmpty() && "=+-@".indexOf(valeur.charAt(0)) >= 0 && !estNombre(valeur) ? "'" + valeur : valeur;
        boolean doitCiter = neutralisee.contains(";") || neutralisee.contains("\"") || neutralisee.contains("\n") || neutralisee.contains("\r");
        return doitCiter ? "\"" + neutralisee.replace("\"", "\"\"") + "\"" : neutralisee;
    }

    private static boolean estNombre(String valeur) {
        return valeur.matches("-?\\d+(\\.\\d+)?");
    }
}
