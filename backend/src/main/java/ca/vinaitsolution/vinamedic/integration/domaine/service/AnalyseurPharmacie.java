package ca.vinaitsolution.vinamedic.integration.domaine.service;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinamedic.integration.domaine.exception.IdentifiantSourceInvalide;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageAdministration;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageHl7;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessagePharmacieIncomplet;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.champ;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.composantes;
import static ca.vinaitsolution.vinamedic.integration.domaine.service.SegmentsHl7.premiere;

/**
 * Analyse d'un RAS^O17 HL7 v2.5.1 (VM-04, docs/stories/VM-04.md §4.2) : PID, PV1-19 facultatif, puis un groupe par ORC (ORC-2.1
 * ordonnance, ORC-3.1 ordre exécuté — seul identifiant retenu, jamais remplacé par ORC-2 —, TQ1-3.1 ou RXE-1.2, RXR-1.1) avec ses
 * RXA. L'en-tête lisible, un segment ou un champ obligatoire absent, trop long ou mal formé donne un message incomplet : mis en
 * exception à motif nommé, que seule la source corrige en le renvoyant (non proposé au rejeu depuis l'écran, VM-04b, R3). Les
 * valeurs métier (statut, action, quantité, codes) sont jugées plus loin.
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
    static final int LONGUEUR_NOM = 120;

    private AnalyseurPharmacie() {
    }

    /** Le RAS analysé, ou, s'il manque un segment ou un champ obligatoire, sa forme incomplète (en-tête seulement). */
    static MessageHl7 analyser(AnalyseurHl7.Entete entete, SegmentsHl7 segments) {
        try {
            return administrations(entete, segments);
        } catch (ValidationEchouee incomplet) {
            return new MessagePharmacieIncomplet(entete.evenement(), entete.controle(),
                    MessagePharmacieIncomplet.Defaut.SEGMENT_OBLIGATOIRE_ABSENT);
        } catch (IdentifiantSourceInvalide invalide) {
            return new MessagePharmacieIncomplet(entete.evenement(), entete.controle(),
                    MessagePharmacieIncomplet.Defaut.IDENTIFIANT_SOURCE_INVALIDE);
        }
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
        String execute = exiger(premiere(orc, 3), LONGUEUR_CODE);
        String voie = segment(ordre, "RXR").map(rxr -> premiere(rxr, 1)).filter(code -> !code.isEmpty())
                .orElseThrow(AnalyseurHl7::illisible);
        Contexte contexte = new Contexte(execute, ordonnance, frequence(ordre), exiger(voie, LONGUEUR_CODE), prescripteur(orc));
        List<MessageAdministration.Dose> doses = ordre.stream().filter(segment -> "RXA".equals(segment[0]))
                .map(rxa -> dose(contexte, rxa)).toList();
        if (doses.isEmpty()) {
            throw AnalyseurHl7.illisible();
        }
        return doses;
    }

    private static MessageAdministration.Dose dose(Contexte contexte, String[] rxa) {
        String identifiant = identifiant(contexte.execute(), exiger(champ(rxa, 2), LONGUEUR_TABLE));
        MessageAdministration.Produit produit = new MessageAdministration.Produit(exiger(premiere(rxa, 5), LONGUEUR_CODE),
                quantite(champ(rxa, 6)), exiger(premiere(rxa, 7), LONGUEUR_CODE), contexte.voie());
        return new MessageAdministration.Dose(identifiant, contexte.ordonnance(), contexte.frequence(),
                AnalyseurHl7.horodatage(champ(rxa, 3)), produit, table(premiere(rxa, 20)), table(premiere(rxa, 21)),
                contexte.prescripteur());
    }

    /**
     * Médecin prescripteur de l'ordre (ORC-12, XCN) : identifiant (ORC-12.1, borné), nom « famille, prénom » (ORC-12.2, ORC-12.3,
     * borné) ; absent si ORC-12.1 est vide. Un champ trop long rend le message illisible, comme les autres identifiants.
     */
    static Optional<MessageAdministration.Prescripteur> prescripteur(String[] orc) {
        String[] composantes = composantes(champ(orc, 12));
        Optional<String> identifiant = borne(composantes[0], LONGUEUR_ORDONNANCE);
        Optional<String> nom = borne(String.join(", ", Arrays.stream(composantes).skip(1).limit(2)
                .filter(partie -> !partie.isBlank()).toList()), LONGUEUR_NOM);
        return identifiant.map(code -> new MessageAdministration.Prescripteur(code, nom));
    }

    /**
     * Clé de l'administration chez la source : ORC-3.1, « - », RXA-2. RXA-2 est un nombre (HL7 NM) et la clé tient dans la colonne
     * qui la conserve ; sinon aucun rejeu du même contenu ne pourrait réussir (VM-04b).
     */
    static String identifiant(String ordre, String rang) {
        String identifiant = ordre + "-" + rang;
        if (!rang.matches("\\d{1,10}") || identifiant.length() > LONGUEUR_IDENTIFIANT) {
            throw new IdentifiantSourceInvalide();
        }
        return identifiant;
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
    private record Contexte(String execute, Optional<String> ordonnance, Optional<String> frequence, String voie,
                            Optional<MessageAdministration.Prescripteur> prescripteur) {
    }
}
