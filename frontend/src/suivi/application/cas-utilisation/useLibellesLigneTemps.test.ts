import { describe, expect, it } from "vitest";
import type { Antibiotique, Mesure } from "../../domaine/modele/LigneTemps";
import { useLibellesLigneTemps } from "./useLibellesLigneTemps";

const traduire = (cle: string) => `[${cle}]`;
const ANTIBIOTIQUE: Antibiotique = { antimicrobien: { id: null, code: "PIP-TAZO", abreviation: "PTZ",
  libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" } }, voie: "IV", debut: "2026-11-02",
fin: "2026-11-04", commenceAvant: false, continueApres: false, jours: [] };
const MESURE: Mesure = { resultatId: "b-1", preleveLe: "2026-11-06T07:00:00", jour: "2026-11-06", valeur: "<=0.5", nombre: 0.5,
  unite: "mg/L", statut: "FINAL" };

describe("useLibellesLigneTemps", () => {
  it("nomme l'antibiotique dans la langue courante, en toutes lettres et abrégé, voie comprise", () => {
    // Act
    const libelles = useLibellesLigneTemps(traduire, "en-CA");

    // Assert
    expect(libelles.antibiotique(ANTIBIOTIQUE)).toBe("Piperacillin-tazobactam IV");
    expect(libelles.antibiotiqueAbrege(ANTIBIOTIQUE)).toBe("PTZ IV");
  });

  it("garde le code d'un antibiotique sans abréviation ni libellé, et un texte de repli sans code", () => {
    // Arrange
    const sansNom = { ...ANTIBIOTIQUE, antimicrobien: { id: null, code: null, abreviation: null, libelles: {} } };

    // Act
    const libelles = useLibellesLigneTemps(traduire, "fr-CA");

    // Assert
    expect(libelles.antibiotiqueAbrege({ ...ANTIBIOTIQUE, antimicrobien: { ...ANTIBIOTIQUE.antimicrobien, abreviation: null } }))
      .toBe("PIP-TAZO IV");
    expect(libelles.antibiotique(sansNom)).toBe("[suivi.antibiotiqueRetire] IV");
    expect(libelles.antibiotiqueAbrege(sansNom)).toBe("[suivi.antibiotiqueRetire] IV");
  });

  it("écrit la valeur avec son comparateur typographique et son unité, à la française", () => {
    // Act
    const libelles = useLibellesLigneTemps(traduire, "fr-CA");

    // Assert
    expect(libelles.mesure(MESURE)).toBe("≤ 0,5 mg/L");
    expect(libelles.mesure({ ...MESURE, valeur: "=7", nombre: 7, unite: null })).toBe("7");
    expect(libelles.mesure({ ...MESURE, valeur: "182", nombre: 182 })).toBe("182 mg/L");
  });

  it("nomme une valeur de catalogue, son code à défaut de libellé, le repli à défaut de code", () => {
    // Act
    const libelles = useLibellesLigneTemps(traduire, "fr-CA");

    // Assert
    expect(libelles.valeur({ id: "a", code: "CRP", abreviation: null, libelles: { "fr-CA": "Protéine C réactive" } }, "?"))
      .toBe("Protéine C réactive");
    expect(libelles.valeur({ id: "a", code: "CRP", abreviation: null, libelles: {} }, "?")).toBe("CRP");
    expect(libelles.valeur({ id: "a", code: null, abreviation: null, libelles: {} }, "?")).toBe("?");
  });

  it("date un jour civil sans décalage de fuseau", () => {
    // Act
    const libelles = useLibellesLigneTemps(traduire, "fr-CA");

    // Assert
    expect(libelles.jourCourt("2026-11-01")).toBe("1 nov.");
    expect(libelles.jourLong("2026-11-01")).toBe("dimanche 1 novembre 2026");
    expect(libelles.nombre(13.5)).toBe("13,5");
  });
});
