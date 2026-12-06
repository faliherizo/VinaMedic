package ca.vinaitsolution.vinamedic.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinamedic.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinamedic.identite.application.mappeur.JournalAccesMappeur;
import ca.vinaitsolution.vinamedic.identite.application.port.ChaineJournalAccesLecture;
import ca.vinaitsolution.vinamedic.identite.application.port.EmpreinteJournalAcces;
import ca.vinaitsolution.vinamedic.identite.application.requete.VerifierJournalAccesRequete;
import ca.vinaitsolution.vinamedic.identite.application.vue.VerificationJournalAccesVue;
import ca.vinaitsolution.vinamedic.identite.domaine.entite.MaillonJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.service.ChaineJournalAcces;
import ca.vinaitsolution.vinamedic.identite.domaine.valeur.TeteJournalAcces;

import java.util.List;
import java.util.Optional;

/**
 * Vérifie la chaîne du journal des accès du tenant par tranches de {@value ChaineJournalAccesLecture#TAILLE_TRANCHE}, lues sur la clé du
 * rang, toutes dans un même instantané (EF-34, VM-21, ADR 0064) : une rétention ou une écriture concurrente n'y apparaît pas. Une
 * tête en avance sur le dernier maillon lu trahit des maillons retirés en fin de chaîne. Une chaîne sans maillon conservé est intègre : la
 * rétention peut les avoir tous retirés.
 */
public class VerifierJournalAccesGestionnaire {

    private final ChaineJournalAccesLecture lecture;
    private final EmpreinteJournalAcces calcul;

    public VerifierJournalAccesGestionnaire(ChaineJournalAccesLecture lecture, EmpreinteJournalAcces calcul) {
        this.lecture = lecture;
        this.calcul = calcul;
    }

    @LectureComposeeBornee(borne = "une seule vue (intégrité, maillons vérifiés, premier rang altéré)")
    public VerificationJournalAccesVue traiter(VerifierJournalAccesRequete requete) {
        return lecture.parcourir(requete.locataire(), this::verifier);
    }

    private VerificationJournalAccesVue verifier(ChaineJournalAccesLecture.Instantane instantane) {
        TeteJournalAcces tete = instantane.tete().orElse(TeteJournalAcces.INITIALE);
        List<MaillonJournalAcces> premiere = tranche(instantane, 0, tete);
        if (premiere.isEmpty()) {
            return new VerificationJournalAccesVue(true, 0, Optional.empty());
        }
        return parcourir(instantane, tete, premiere);
    }

    private VerificationJournalAccesVue parcourir(ChaineJournalAccesLecture.Instantane instantane, TeteJournalAcces tete,
                                                  List<MaillonJournalAcces> premiere) {
        TeteJournalAcces precedente = ChaineJournalAcces.depart(premiere.getFirst());
        long verifies = 0;
        for (List<MaillonJournalAcces> maillons = premiere; !maillons.isEmpty(); maillons = tranche(instantane, precedente.rang(), tete)) {
            Optional<Long> altere = ChaineJournalAcces.premierRangAltere(precedente, maillons, calcul::empreinte);
            if (altere.isPresent()) {
                return new VerificationJournalAccesVue(false, verifies + altere.get() - precedente.rang() - 1, altere);
            }
            verifies += maillons.size();
            precedente = maillons.getLast().commeTete();
        }
        Optional<Long> manquant = ChaineJournalAcces.rangManquantEnFin(precedente, tete);
        return new VerificationJournalAccesVue(manquant.isEmpty(), verifies, manquant);
    }

    private static List<MaillonJournalAcces> tranche(ChaineJournalAccesLecture.Instantane instantane, long apres, TeteJournalAcces tete) {
        return instantane.tranche(apres, tete.rang()).stream().map(JournalAccesMappeur::maillon).toList();
    }
}
