import { describe, expect, it } from "vitest";
import type { Antibiogramme, VersionAntibiogramme } from "../modele/Antibiogramme";
import { datesDePrelevement } from "./prelevements";

function version(numero: number, preleveLe: string): VersionAntibiogramme {
  return { numero, statut: "FINAL", organisme: { id: "o", code: "MRSA", libelles: {} }, typeSpecimenId: "t", sejourId: null, preleveLe,
    recuLe: "2026-11-03T13:00:00Z", sensibilites: [] };
}

function antibiogramme(id: string, versions: readonly VersionAntibiogramme[]): Antibiogramme {
  return { id, resultatId: `r-${id}`, identifiantSource: "L-1", numeroIsolat: "1", versions };
}

describe("datesDePrelevement", () => {
  it("rend le jour de prélèvement de la version courante de chaque antibiogramme, sans doublon, le plus récent d'abord", () => {
    // Arrange
    const antibiogrammes = [
      antibiogramme("a", [version(1, "2026-10-01T08:00:00"), version(2, "2026-10-02T07:00:00")]),
      antibiogramme("b", [version(1, "2026-11-02T07:00:00")]),
      antibiogramme("c", [version(1, "2026-10-02T19:30:00")]),
      antibiogramme("d", []),
    ];

    // Act
    const dates = datesDePrelevement(antibiogrammes);

    // Assert
    expect(dates).toEqual(["2026-11-02", "2026-10-02"]);
  });
});
