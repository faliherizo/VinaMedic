package ca.vinaitsolution.vinamedic.microbiologie.domaine;

import ca.vinaitsolution.vinamedic.microbiologie.domaine.service.ReglesCumul;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CodeAntimicrobien;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.CompteInterpretations;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.Interpretation;
import ca.vinaitsolution.vinamedic.microbiologie.domaine.valeur.IsolatCandidat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.entry;

/** Règles CLSI M39 de l'antibiogramme cumulé (VM-14, R-4 et R-5) : premier isolat, interprétation retenue, comptes. */
class ReglesCumulTest {

    private static final UUID P1 = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID P2 = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID ECOLI = UUID.fromString("00000000-0000-4000-8000-0000000000e1");
    private static final UUID SAUR = UUID.fromString("00000000-0000-4000-8000-0000000000e2");
    private static final CodeAntimicrobien CEFTRI = new CodeAntimicrobien("CEFTRI");
    private static final CodeAntimicrobien MERO = new CodeAntimicrobien("MERO");

    /** Usager et organisme d'un isolat. */
    private record Souche(UUID patient, UUID organisme) {
    }

    private static IsolatCandidat candidat(String id, Souche souche, String jour, IsolatCandidat.Ligne... lignes) {
        return new IsolatCandidat(UUID.fromString(id), souche.patient(), souche.organisme(), LocalDateTime.parse(jour + "T07:00"),
                List.of(lignes));
    }

    private static IsolatCandidat.Ligne ligne(CodeAntimicrobien antimicrobien, Interpretation interpretation) {
        return new IsolatCandidat.Ligne(antimicrobien, interpretation);
    }

    @Test
    void doitRetenirLePremierIsolatParUsagerEtOrganismeQuelQueSoitSonProfil() {
        // Arrange
        IsolatCandidat premier = candidat("00000000-0000-4000-8000-00000000a001", new Souche(P1, ECOLI), "2026-01-10",
                ligne(CEFTRI, Interpretation.R));
        IsolatCandidat suivant = candidat("00000000-0000-4000-8000-00000000a002", new Souche(P1, ECOLI), "2026-03-02",
                ligne(CEFTRI, Interpretation.S));
        IsolatCandidat autreEspece = candidat("00000000-0000-4000-8000-00000000a003", new Souche(P1, SAUR), "2026-02-01",
                ligne(MERO, Interpretation.S));
        IsolatCandidat autreUsager = candidat("00000000-0000-4000-8000-00000000a004", new Souche(P2, ECOLI), "2026-04-01",
                ligne(CEFTRI, Interpretation.S));

        // Act
        List<IsolatCandidat> premiers = ReglesCumul.premiersIsolats(List.of(suivant, autreUsager, premier, autreEspece));

        // Assert
        assertThat(premiers).containsExactly(premier, autreEspece, autreUsager);
    }

    @Test
    void doitDepartagerUnMemePrelevementParLaFormeTextuelleDeLIdentifiant() {
        // Arrange
        IsolatCandidat petit = candidat("7fffffff-0000-4000-8000-000000000001", new Souche(P1, ECOLI), "2026-01-10",
                ligne(CEFTRI, Interpretation.S));
        IsolatCandidat grand = candidat("80000000-0000-4000-8000-000000000001", new Souche(P1, ECOLI), "2026-01-10",
                ligne(CEFTRI, Interpretation.R));

        // Act
        List<IsolatCandidat> premiers = ReglesCumul.premiersIsolats(List.of(petit, grand));

        // Assert
        assertThat(premiers).containsExactly(petit);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({"S,S", "S I,I", "I S,I", "S R,R", "R I S,R", "I I,I"})
    void doitRetenirLInterpretationLaMoinsSensible(String interpretations, Interpretation attendue) {
        // Arrange
        List<Interpretation> lues = Arrays.stream(interpretations.split(" ")).map(Interpretation::lire).toList();

        // Act
        Interpretation retenue = ReglesCumul.interpretationRetenue(lues);

        // Assert
        assertThat(retenue).isEqualTo(attendue);
    }

    @Test
    void doitExigerAuMoinsUneInterpretation() {
        // Arrange
        List<Interpretation> aucune = List.of();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> ReglesCumul.interpretationRetenue(aucune));
    }

    @Test
    void doitCompterChaquePremierIsolatUneFoisParMolecule() {
        // Arrange
        List<IsolatCandidat> premiers = List.of(
                candidat("00000000-0000-4000-8000-00000000a001", new Souche(P1, ECOLI), "2026-01-10", ligne(CEFTRI, Interpretation.R),
                        ligne(MERO, Interpretation.S)),
                candidat("00000000-0000-4000-8000-00000000a003", new Souche(P2, ECOLI), "2026-02-05", ligne(CEFTRI, Interpretation.S),
                        ligne(CEFTRI, Interpretation.I), ligne(MERO, Interpretation.S)),
                candidat("00000000-0000-4000-8000-00000000a008", new Souche(P1, SAUR), "2026-01-15", ligne(MERO, Interpretation.S)));

        // Act
        Map<ReglesCumul.CleCase, CompteInterpretations> comptes = ReglesCumul.compter(premiers);

        // Assert
        assertThat(comptes).containsOnly(entry(new ReglesCumul.CleCase(ECOLI, CEFTRI), new CompteInterpretations(0, 1, 1)),
                entry(new ReglesCumul.CleCase(ECOLI, MERO), new CompteInterpretations(2, 0, 0)),
                entry(new ReglesCumul.CleCase(SAUR, MERO), new CompteInterpretations(1, 0, 0)));
    }

    @Test
    void doitCompterLesPremiersIsolatsParOrganisme() {
        // Arrange
        List<IsolatCandidat> premiers = List.of(candidat("00000000-0000-4000-8000-00000000a001", new Souche(P1, ECOLI), "2026-01-10"),
                candidat("00000000-0000-4000-8000-00000000a003", new Souche(P2, ECOLI), "2026-02-05"),
                candidat("00000000-0000-4000-8000-00000000a008", new Souche(P1, SAUR), "2026-01-15"));

        // Act
        Map<UUID, Integer> isolats = ReglesCumul.isolatsParOrganisme(premiers);

        // Assert
        assertThat(isolats).containsOnly(entry(ECOLI, 2), entry(SAUR, 1));
    }
}
