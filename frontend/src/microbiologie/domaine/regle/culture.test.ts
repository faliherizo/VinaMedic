import { describe, expect, it } from "vitest";
import type { Antibiogramme, Sensibilite, VersionAntibiogramme } from "../modele/Antibiogramme";
import { culturesDe, lignesAntibiotiques, type Culture } from "./culture";

const PTZ = { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" } };
const MEM = { code: "MERO", abreviation: "MEM", libelles: { "fr-CA": "Méropénem" } };
const VAN = { code: "VANCO", abreviation: null, libelles: { "fr-CA": "Vancomycine" } };

function ligne(antimicrobien: Sensibilite["antimicrobien"], interpretation: Sensibilite["interpretation"]): Sensibilite {
  return { antimicrobien, interpretation, valeur: null, unite: null, methode: null };
}

const V1: VersionAntibiogramme = { numero: 1, statut: "PRELIMINAIRE", organisme: { id: "o-1", code: "MRSA", libelles: {} },
  typeSpecimenId: "t-1", sejourId: null, preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-02T13:00:00Z", sensibilites: [ligne(PTZ, "S")] };
const V2: VersionAntibiogramme = { ...V1, numero: 2, statut: "FINAL", sensibilites: [ligne(PTZ, "R"), ligne(MEM, "S")] };
const A1: Antibiogramme = { id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [V1, V2] };
const A2: Antibiogramme = { id: "a-2", resultatId: "r-2", identifiantSource: "L-2", numeroIsolat: "1",
  versions: [{ ...V1, preleveLe: "2026-11-05T08:00:00" }] };
const V3: VersionAntibiogramme = { ...V1, sensibilites: [ligne(VAN, "I"), ligne(MEM, "R")] };
const A3: Antibiogramme = { id: "a-3", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "2", versions: [V3] };

describe("culturesDe", () => {
  it("regroupe les isolats par culture dans l'ordre de première apparition, version courante = la dernière", () => {
    // Act
    const cultures = culturesDe([A1, A2, A3]);

    // Assert
    expect(cultures.map((culture) => [culture.resultatId, culture.identifiantSource, culture.preleveLe, culture.isolats.length]))
      .toEqual([["r-1", "L-1", "2026-11-02T07:00:00", 2], ["r-2", "L-2", "2026-11-05T08:00:00", 1]]);
    expect(cultures[0]?.isolats[0]).toEqual({ antibiogramme: A1, courante: V2, anterieures: [V1] });
  });

  it("ignore un antibiogramme sans version", () => {
    // Act
    const cultures = culturesDe([{ ...A1, versions: [] }]);

    // Assert
    expect(cultures).toEqual([]);
  });
});

describe("lignesAntibiotiques", () => {
  it("croise chaque antibiotique de la version courante avec chaque isolat, non testé valant null", () => {
    // Arrange
    const culture: Culture = { resultatId: "r-1", identifiantSource: "L-1", preleveLe: "2026-11-02T07:00:00", isolats: [
      { antibiogramme: A1, courante: V2, anterieures: [V1] }, { antibiogramme: A3, courante: V3, anterieures: [] }] };

    // Act
    const lignes = lignesAntibiotiques(culture);

    // Assert
    expect(lignes).toEqual([
      { antimicrobien: PTZ, cellules: [{ antibiogramme: "a-1", sensibilite: ligne(PTZ, "R") }, { antibiogramme: "a-3", sensibilite: null }] },
      { antimicrobien: MEM, cellules: [{ antibiogramme: "a-1", sensibilite: ligne(MEM, "S") }, { antibiogramme: "a-3", sensibilite: ligne(MEM, "R") }] },
      { antimicrobien: VAN, cellules: [{ antibiogramme: "a-1", sensibilite: null }, { antibiogramme: "a-3", sensibilite: ligne(VAN, "I") }] },
    ]);
  });
});
