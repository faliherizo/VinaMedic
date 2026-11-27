import { describe, expect, it } from "vitest";
import { enMajuscules } from "./saisie";

describe("enMajuscules", () => {
  it("retire les espaces de bord et met en majuscules", () => {
    // Act
    const code = enMajuscules("  pip-tazo ");

    // Assert
    expect(code).toBe("PIP-TAZO");
  });
});
