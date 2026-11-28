import { describe, expect, it } from "vitest";
import type { Antibiotique, Culture, LigneTemps, Mesure, SejourLigneTemps } from "../modele/LigneTemps";
import { dosesDuJour, estVide, evenementsDuJour, fenetreVoisine, joursDe, jourDuSejour, mesuresDuJour } from "./axe";

const SANS_NOM = { id: null, code: "PIP-TAZO", abreviation: null, libelles: {} };
const ANTIBIOTIQUE: Antibiotique = { antimicrobien: SANS_NOM, voie: "IV", debut: "2026-11-02", fin: "2026-11-04", commenceAvant: false,
  continueApres: false, jours: [{ jour: "2026-11-02", nombre: 3, quantiteTotale: 13.5, unite: "G" },
    { jour: "2026-11-04", nombre: 1, quantiteTotale: 4.5, unite: "G" }] };
const CULTURE: Culture = { resultatId: "r-1", specimen: { id: "s-1", code: null, abreviation: null, libelles: {} },
  preleveLe: "2026-11-03T08:00:00", jourPrelevement: "2026-11-03", isolats: [], versions: [
    { numero: 1, statut: "PRELIMINAIRE", recuLe: "2026-11-04T03:30:00Z", jourReception: "2026-11-03", organismes: [] },
    { numero: 2, statut: "FINAL", recuLe: "2026-11-05T15:00:00Z", jourReception: "2026-11-05", organismes: [] }] };
const SEJOUR: SejourLigneTemps = { id: "j-1", admisLe: "2026-11-01T09:00:00", jourAdmission: "2026-11-01", sortiLe: "2026-11-05T10:00:00",
  jourSortie: "2026-11-05" };
const VIDE: LigneTemps = { patientId: "p-1", du: "2026-11-01", au: "2026-11-14", sejours: [], antibiotiques: [], cultures: [], analyses: [] };

describe("joursDe", () => {
  it("rend chaque jour civil de la fenêtre, bornes comprises, à travers un changement d'heure", () => {
    // Act
    const jours = joursDe({ du: "2026-10-31", au: "2026-11-02" });

    // Assert
    expect(jours).toEqual(["2026-10-31", "2026-11-01", "2026-11-02"]);
  });

  it("ne rend aucun jour pour une fenêtre inversée", () => {
    // Act
    const jours = joursDe({ du: "2026-11-02", au: "2026-11-01" });

    // Assert
    expect(jours).toEqual([]);
  });
});

describe("fenetreVoisine", () => {
  it("décale la fenêtre de sa propre longueur vers le passé", () => {
    // Act
    const precedente = fenetreVoisine({ du: "2026-11-01", au: "2026-11-14" }, -1);

    // Assert
    expect(precedente).toEqual({ du: "2026-10-18", au: "2026-10-31" });
  });

  it("décale la fenêtre de sa propre longueur vers l'avenir", () => {
    // Act
    const suivante = fenetreVoisine({ du: "2026-11-01", au: "2026-11-14" }, 1);

    // Assert
    expect(suivante).toEqual({ du: "2026-11-15", au: "2026-11-28" });
  });
});

describe("estVide", () => {
  it("dit vide une ligne du temps sans aucune famille", () => {
    // Act
    const vide = estVide(VIDE);

    // Assert
    expect(vide).toBe(true);
  });

  it("dit non vide une ligne du temps qui n'a qu'une analyse", () => {
    // Act
    const vide = estVide({ ...VIDE, analyses: [{ analyse: SANS_NOM, mesures: [] }] });

    // Assert
    expect(vide).toBe(false);
  });
});

describe("jourDuSejour", () => {
  it("distingue l'admission, la présence, la sortie et les jours hors séjour", () => {
    // Act
    const etats = ["2026-10-31", "2026-11-01", "2026-11-03", "2026-11-05", "2026-11-06"].map((jour) => jourDuSejour(SEJOUR, jour));

    // Assert
    expect(etats).toEqual([null, "ADMISSION", "PRESENT", "SORTIE", null]);
  });

  it("tient un séjour en cours pour présent jusqu'au bout de la fenêtre", () => {
    // Act
    const etat = jourDuSejour({ ...SEJOUR, sortiLe: null, jourSortie: null }, "2026-11-14");

    // Assert
    expect(etat).toBe("PRESENT");
  });
});

describe("dosesDuJour", () => {
  it("rend les doses d'un jour de la période, aucune un jour toléré sans dose, rien hors de la période", () => {
    // Act
    const doses = ["2026-11-01", "2026-11-02", "2026-11-03", "2026-11-05"].map((jour) => dosesDuJour(ANTIBIOTIQUE, jour)?.length ?? null);

    // Assert
    expect(doses).toEqual([null, 1, 0, null]);
  });
});

describe("evenementsDuJour", () => {
  it("place le prélèvement et la version préliminaire reçue le même jour, puis la version finale", () => {
    // Act
    const evenements = ["2026-11-03", "2026-11-04", "2026-11-05"].map((jour) => evenementsDuJour(CULTURE, jour));

    // Assert
    expect(evenements).toEqual([[{ nature: "PRELEVEMENT" }, { nature: "PRELIMINAIRE", numero: 1 }], [],
      [{ nature: "FINAL", numero: 2 }]]);
  });
});

describe("mesuresDuJour", () => {
  it("garde les mesures de ce jour seulement", () => {
    // Arrange
    const mesure: Mesure = { resultatId: "b-1", preleveLe: "2026-11-06T07:00:00", jour: "2026-11-06", valeur: "<5", nombre: 5,
      unite: "mg/L", statut: "FINAL" };

    // Act
    const mesures = mesuresDuJour([mesure, { ...mesure, jour: "2026-11-07" }], "2026-11-06");

    // Assert
    expect(mesures).toEqual([mesure]);
  });
});
