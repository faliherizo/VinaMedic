import { describe, expect, it } from "vitest";
import { libelleType } from "./Patient";

const TYPES = [{ id: "t-nas", libelles: { "fr-CA": "NAS", "en-CA": "SIN" } }, { id: "t-nam", libelles: { "fr-CA": "NAM" } }];

describe("libelleType", () => {
  it.each([
    ["t-nas", "en-CA", "SIN"],
    ["t-nam", "en-CA", "NAM"],
    ["t-retire", "fr-CA", undefined],
  ])("type %s en %s → %s", (id, langue, attendu) => {
    // Act
    const libelle = libelleType(TYPES, id, langue);

    // Assert
    expect(libelle).toBe(attendu);
  });
});
