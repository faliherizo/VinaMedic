import { describe, expect, it } from "vitest";
import type { Chirurgie } from "../modele/Prophylaxie";
import { heureLisible, nomDuCas, periodeParDefaut, tauxLisible } from "./prophylaxie";

const CAS: Chirurgie = { id: "c-1", patientId: "p-1", type: { code: "ORTHO-PTH", libelles: { "fr-CA": "Prothèse de hanche" } },
  incisionLe: "2026-11-20T08:30:00", finLe: "2026-11-20T10:00:00", saisiePar: null, estAnnulee: false, motifAnnulation: null, version: 0 };

describe("règles d'affichage de l'antibioprophylaxie (VM-11)", () => {
  it("propose les 30 derniers jours, aujourd'hui compris", () => {
    // Act
    const periode = periodeParDefaut(new Date(2026, 10, 28, 12, 0));

    // Assert
    expect(periode).toEqual({ du: "2026-10-30", au: "2026-11-28" });
  });

  it("écrit le taux de conformité au dixième selon la langue, un tiret sans chirurgie jugée", () => {
    // Act
    const taux = [tauxLisible(87.5, "fr-CA"), tauxLisible(87.5, "en-CA"), tauxLisible(null, "fr-CA")];

    // Assert
    expect(taux.map((texte) => texte.replace(/\s/gu, " "))).toEqual(["87,5 %", "87.5%", "—"]);
  });

  it("écrit l'heure locale de l'établissement sans la convertir de fuseau", () => {
    // Act
    const heure = heureLisible("2026-11-20T08:30:00", "en-CA");

    // Assert
    expect(heure).toContain("8:30");
  });

  it("nomme un cas par son type traduit, à défaut son code, et son heure d'incision", () => {
    // Act
    const noms = [nomDuCas(CAS, "fr-CA"), nomDuCas({ ...CAS, type: { code: "AUTRE", libelles: {} } }, "fr-CA")];

    // Assert
    expect(noms.map((nom) => nom.type)).toEqual(["Prothèse de hanche", "AUTRE"]);
    expect(noms[0]?.incision).toContain("08 h 30");
  });
});
