import { describe, expect, it } from "vitest";
import { identifiantCourt } from "./identifiantCourt";

describe("identifiantCourt", () => {
  it("garde les huit premiers caractères de l'identifiant interne", () => {
    // Arrange
    const patientId = "5e080000-0000-4000-8000-000000000001";

    // Act
    const court = identifiantCourt(patientId);

    // Assert
    expect(court).toBe("5e080000");
  });
});
