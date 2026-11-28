package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdministration;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.composantes;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse d'un RAS^O17 HL7 v2.5.1 (VM-04, docs/stories/VM-04.md §4.2) : PID, PV1-19 facultatif, puis un groupe par ORC (ORC-2.1,
 * ORC-3.1, TQ1-3.1 ou RXE-1.2, RXR-1.1) avec ses RXA. Un champ structurel absent, trop long ou mal formé rend le message
 * illisible (rien n'est conservé) ; les valeurs métier (statut, action, quantité nulle, codes inconnus) sont jugées plus loin.
 */
final class AnalyseurPharmacie {

    static final int ORDRES_MAXIMAUX = 20;
    static final int DOSES_MAXIMALES = 50;
    static final int LONGUEUR_IDENTIFIANT = 60;
    static final int LONGUEUR_ORDONNANCE = 60;
    static final int LONGUEUR_FREQUENCE = 20;
    static final int LONGUEUR_CODE = 100;
    static final int LONGUEUR_QUANTITE = 20;
    static final int LONGUEUR_TABLE = 10;

    private AnalyseurPharmacie() {
    }

    static MessageAdministration administrations(AnalyseurHl7.Entete entete, SegmentsHl7 segments) {
        String[] pid = segments.exiger("PID");
        Optional<String> visite = segments.premier("PV1").map(pv1 -> premiere(pv1, 19)).filter(numero -> !numero.isEmpty());
        List<List<String[]>> ordres = ordres(segments.tous());
        if (ordres.isEmpty() || ordres.size() > ORDRES_MAXIMAUX) {
            throw AnalyseurHl7.illisible();
        }
        List<MessageAdministration.Dose> doses = ordres.stream().flatMap(ordre -> doses(ordre).stream()).toList();
        if (doses.size() > DOSES_MAXIMALES) {
            throw AnalyseurHl7.illisible();
        }
        return new MessageAdministration(entete.evenement(), entete.controle(), AnalyseurHl7.patient(pid), visite, doses);
    }

    private static List<List<String[]>> ordres(List<String[]> segments) {
        List<List<String[]>> ordres = new ArrayList<>();
        for (String[] segment : segments) {
            if ("ORC".equals(segment[0])) {
                ordres.add(new ArrayList<>());
            }
            if (!ordres.isEmpty()) {
                ordres.getLast().add(segment);
            }
        }
        return ordres;
    }

    /** Doses d'un ordre : au moins un RXA et un RXR ; contexte de l'ordre commun à ses doses. */
    private static List<MessageAdministration.Dose> doses(List<String[]> ordre) {
        String[] orc = ordre.getFirst();
        Optional<String> ordonnance = borne(premiere(orc, 2), LONGUEUR_ORDONNANCE);
        String execute = exiger(premiere(orc, 3).isEmpty() ? premiere(orc, 2) : premiere(orc, 3), LONGUEUR_IDENTIFIANT);
        String voie = segment(ordre, "RXR").map(rxr -> premiere(rxr, 1)).filter(code -> !code.isEmpty())
                .orElseThrow(AnalyseurHl7::illisible);
        Contexte contexte = new Contexte(execute, ordonnance, frequence(ordre), exiger(voie, LONGUEUR_CODE));
        List<MessageAdministration.Dose> doses = ordre.stream().filter(segment -> "RXA".equals(segment[0]))
                .map(rxa -> dose(contexte, rxa)).toList();
        if (doses.isEmpty()) {
            throw AnalyseurHl7.illisible();
        }
        return doses;
    }

    private static MessageAdministration.Dose dose(Contexte contexte, String[] rxa) {
        String rang = exiger(champ(rxa, 2), LONGUEUR_TABLE);
        String identifiant = exiger(contexte.execute() + "-" + rang, LONGUEUR_IDENTIFIANT);
        MessageAdministration.Produit produit = new MessageAdministration.Produit(exiger(premiere(rxa, 5), LONGUEUR_CODE),
                quantite(champ(rxa, 6)), exiger(premiere(rxa, 7), LONGUEUR_CODE), contexte.voie());
        return new MessageAdministration.Dose(identifiant, contexte.ordonnance(), contexte.frequence(),
                AnalyseurHl7.horodatage(champ(rxa, 3)), produit, table(premiere(rxa, 20)), table(premiere(rxa, 21)));
    }

    /** TQ1-3.1 (motif de répétition), à défaut l'intervalle de RXE-1 (composante 2, première sous-composante). */
    private static Optional<String> frequence(List<String[]> ordre) {
        Optional<String> tq1 = segment(ordre, "TQ1").map(segment -> premiere(segment, 3)).filter(Predicate.not(String::isEmpty));
        Optional<String> rxe = segment(ordre, "RXE").map(segment -> composantes(champ(segment, 1)))
                .filter(tq -> tq.length > 1).map(tq -> tq[1].split("&", -1)[0]).filter(Predicate.not(String::isEmpty));
        return tq1.or(() -> rxe).map(valeur -> exiger(valeur, LONGUEUR_FREQUENCE));
    }

    private static Optional<String[]> segment(List<String[]> ordre, String nom) {
        return ordre.stream().filter(segment -> nom.equals(segment[0])).findFirst();
    }

    /** RXA-6 : nombre décimal (le signe est jugé par la pharmacie) ; absent ou mal formé, le message est illisible. */
    static BigDecimal quantite(String valeur) {
        String texte = exiger(valeur, LONGUEUR_QUANTITE);
        if (!texte.matches("[+-]?\\d+(\\.\\d+)?")) {
            throw AnalyseurHl7.illisible();
        }
        return new BigDecimal(texte);
    }

    private static String table(String valeur) {
        if (valeur.length() > LONGUEUR_TABLE) {
            throw AnalyseurHl7.illisible();
        }
        return valeur;
    }

    private static Optional<String> borne(String valeur, int longueur) {
        return valeur.isEmpty() ? Optional.empty() : Optional.of(exiger(valeur, longueur));
    }

    private static String exiger(String valeur, int longueur) {
        if (valeur.isBlank() || valeur.length() > longueur) {
            throw AnalyseurHl7.illisible();
        }
        return valeur;
    }

    /** Ce que l'ordre (ORC, TQ1/RXE, RXR) apporte à chacune de ses doses. */
    private record Contexte(String execute, Optional<String> ordonnance, Optional<String> frequence, String voie) {
    }
}
