package ca.vinaitsolution.vinamedic.rapport.infrastructure.export;

import ca.vinaitsolution.vinamedic.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinamedic.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import org.springframework.context.MessageSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.stream.IntStream;

/** Libellés d'un fichier de rapport tirés des messages du serveur (titre du type, en-têtes de colonne) dans la langue demandée. */
public final class EntetesRapport {

    private EntetesRapport() {
    }

    public static String titre(MessageSource messages, ExportRapport.Entete entete) {
        return messages.getMessage("rapport.type." + entete.titre(), null, Locale.forLanguageTag(entete.langue()));
    }

    public static List<String> colonnes(MessageSource messages, TableauRapportVue tableau, String langue) {
        return tableau.colonnes().stream().map(colonne -> messages.getMessage("rapport.colonne." + colonne.code(), null,
                Locale.forLanguageTag(langue))).toList();
    }

    /** Tableau du rapport pour les formats tabulaires communs (VM-14b) : colonnes traduites, nombres en cellules numériques. */
    public static TableExport table(MessageSource messages, TableauRapportVue tableau, ExportRapport.Entete entete) {
        return new TableExport(titre(messages, entete), TableExport.Contexte.AUCUN, colonnes(messages, tableau, entete.langue()),
                tableau.lignes().stream().map(ligne -> cellules(ligne, tableau.colonnes())).toList());
    }

    private static List<CelluleExport> cellules(List<String> ligne, List<TableauRapportVue.Colonne> colonnes) {
        return IntStream.range(0, ligne.size()).mapToObj(rang -> colonnes.get(rang).nature() == TableauRapportVue.Nature.NOMBRE
                && !ligne.get(rang).isEmpty() ? CelluleExport.nombre(new BigDecimal(ligne.get(rang))) : CelluleExport.de(ligne.get(rang)))
                .toList();
    }

    public static String nom(ExportRapport.Entete entete, String extension) {
        return "rapport-" + entete.titre().toLowerCase(Locale.ROOT) + "-" + entete.produitLe().toString().substring(0, 10) + "." + extension;
    }
}
