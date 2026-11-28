package ca.vinaitsolution.vinamedic.microbiologie.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinamedic.microbiologie.application.port.ExportAntibiogrammeCumule;
import ca.vinaitsolution.vinamedic.microbiologie.application.vue.AntibiogrammeCumuleVue;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Export CSV de l'antibiogramme cumulé (EF-06) : UTF-8 avec marque (Excel reconnaît l'encodage), point-virgule ; toute cellule
 * commençant par = + - @, tabulation ou retour chariot est neutralisée (injection de formule).
 */
@Component
public class CumulCsvAdaptateur implements ExportAntibiogrammeCumule {

    private static final String MARQUE_UTF8 = "﻿";
    private static final String FORMULES = "=+-@\t\r";

    private final TableCumulAdaptateur table;

    public CumulCsvAdaptateur(TableCumulAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public byte[] produire(AntibiogrammeCumuleVue antibiogramme) {
        Stream<List<String>> lignes = table.lignes(antibiogramme).stream()
                .map(cellules -> cellules.stream().map(TableCumulAdaptateur.Cellule::texte).toList());
        return Stream.concat(Stream.of(table.entetes()), lignes).map(CumulCsvAdaptateur::ligne)
                .collect(Collectors.joining("\r\n", MARQUE_UTF8, "\r\n")).getBytes(StandardCharsets.UTF_8);
    }

    private static String ligne(List<String> cellules) {
        return cellules.stream().map(CumulCsvAdaptateur::cellule).collect(Collectors.joining(";"));
    }

    static String cellule(String valeur) {
        String sure = !valeur.isEmpty() && FORMULES.indexOf(valeur.charAt(0)) >= 0 ? "'" + valeur : valeur;
        return "\"" + sure.replace("\"", "\"\"") + "\"";
    }
}
