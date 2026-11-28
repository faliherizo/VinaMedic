import { describe, expect, it } from "vitest";
import type { Consommation } from "../modele/Consommation";
import { estSansConsommation, libellesMolecules } from "./resultat";

const NULS = { ddd: 0, dot: 0, lot: 0, dddPour1000: null, dotPour1000: null, lotPour1000: null, administrations: 0, administrationsSansDdd: 0 };
const VIDE: Consommation = { du: "2026-07-01", au: "2026-07-10", regrouperPar: [], joursPresence: 0, total: NULS,
  lignes: { elements: [], page: 1, totalPages: 0, total: 0 }, nonCalculables: [] };

describe("résultat du calcul", () => {
  it.each([
    ["sans administration, ni non calculable, ni ligne", VIDE, true],
    ["avec des administrations", { ...VIDE, total: { ...NULS, administrations: 2 } }, false],
    ["avec des administrations non calculables seulement", { ...VIDE,
      nonCalculables: [{ motif: "SEJOUR_INCONNU" as const, administrations: 1, molecules: ["CEFTRI"] }] }, false],
    ["avec des lignes de lieux sans consommation", { ...VIDE, lignes: { ...VIDE.lignes, total: 2 } }, false],
  ])("dit s'il n'y a rien à présenter : %s", (_cas, consommation, attendu) => {
    // Act
    const estVide = estSansConsommation(consommation);

    // Assert
    expect(estVide).toBe(attendu);
  });

  it("nomme les molécules connues et garde le code des autres", () => {
    // Arrange
    const connues = [{ code: "FOSFO", abreviation: "FOS", libelles: { "fr-CA": "Fosfomycine" }, classeAtc: "J01XX01" }];

    // Act
    const libelles = libellesMolecules(["FOSFO", "RETIREE"], connues, "fr-CA");

    // Assert
    expect(libelles).toBe("FOS — Fosfomycine, RETIREE");
  });
});
