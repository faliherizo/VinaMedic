import { describe, expect, it } from "vitest";
import type { Antimicrobien } from "../modele/Antimicrobien";
import { changementPropose } from "./surveillance";

const BASE: Antimicrobien = {
  id: "a-1", code: "VANCO", libelles: { "fr-CA": "Vancomycine" }, abreviation: "VAN", codeAtc: "J01XA01", classeAtc: "J01XA",
  estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [], surveillances: [], version: 0,
};

describe("changementPropose", () => {
  it("propose de placer sous surveillance une molécule jamais surveillée", () => {
    // Act
    const changement = changementPropose(BASE);

    // Assert
    expect(changement).toBe("placement");
  });

  it("propose de retirer une molécule dont la période est en cours, même future", () => {
    // Arrange
    const surveillee = { ...BASE, surveillances: [{ debut: "2099-01-01", fin: null }] };

    // Act
    const changement = changementPropose(surveillee);

    // Assert
    expect(changement).toBe("retrait");
  });

  it("propose de replacer sous surveillance une molécule retirée", () => {
    // Arrange
    const retiree = { ...BASE, surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }] };

    // Act
    const changement = changementPropose(retiree);

    // Assert
    expect(changement).toBe("placement");
  });
});
