package ca.vinaitsolution.vinamedic.rapport.infrastructure.export;

import ca.vinaitsolution.vinamedic.rapport.application.port.ExportRapport;
import ca.vinaitsolution.vinamedic.rapport.application.vue.TableauRapportVue;
import org.springframework.context.MessageSource;

import java.util.List;
import java.util.Locale;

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

    public static String nom(ExportRapport.Entete entete, String extension) {
        return "rapport-" + entete.titre().toLowerCase(Locale.ROOT) + "-" + entete.produitLe().toString().substring(0, 10) + "." + extension;
    }
}
