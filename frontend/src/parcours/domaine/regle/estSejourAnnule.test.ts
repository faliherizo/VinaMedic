import { describe, expect, it } from "vitest";
import { estSejourAnnule } from "./estSejourAnnule";

const ADMISSION = { unite: "URG", debut: "2026-11-02T08:30:00", nature: "ADMISSION" as const, annuleLe: null };

describe("estSejourAnnule (VM-20)", () => {
  it("retient le séjour dont l'admission est annulée", () => {
    // Act
    const annule = estSejourAnnule({ mouvements: [{ ...ADMISSION, annuleLe: "2026-11-02T09:00:00" }] });

    // Assert
    expect(annule).toBe(true);
  });

  it("écarte un séjour dont seul un transfert est annulé, et un séjour sans mouvement", () => {
    // Act
    const transfertAnnule = estSejourAnnule({ mouvements: [ADMISSION,
      { unite: "MED", debut: "2026-11-03T10:00:00", nature: "TRANSFERT", annuleLe: "2026-11-03T11:00:00" }] });

    // Assert
    expect(transfertAnnule).toBe(false);
    expect(estSejourAnnule({ mouvements: [] })).toBe(false);
  });
});
