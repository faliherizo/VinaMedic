import { describe, expect, it } from "vitest";
import { ecrireCodesObservation, lireCodesObservation } from "./codesObservation";

describe("codesObservation", () => {
  it("lit les codes séparés par des virgules, des espaces ou des retours à la ligne", () => {
    // Act
    const codes = lireCodesObservation(" 11475-1,ORG\n600-7 ;  LOCAL.2 ");

    // Assert
    expect(codes).toEqual(["11475-1", "ORG", "600-7", "LOCAL.2"]);
  });

  it("ne lit aucun code dans une saisie vide", () => {
    // Act
    const codes = lireCodesObservation("  \n ");

    // Assert
    expect(codes).toEqual([]);
  });

  it("écrit un code par ligne", () => {
    // Act
    const saisie = ecrireCodesObservation(["11475-1", "ORG"]);

    // Assert
    expect(saisie).toBe("11475-1\nORG");
  });
});
