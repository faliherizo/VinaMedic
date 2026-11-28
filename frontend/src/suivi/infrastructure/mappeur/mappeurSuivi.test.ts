import { describe, expect, it } from "vitest";
import type { LigneTempsDto } from "../dto/LigneTempsDto";
import { versLigneTemps } from "./mappeurSuivi";

const SEJOUR = { id: "j-1", admisLe: "2026-10-30T09:00:00", jourAdmission: "2026-10-30" };
const MESURE = { resultatId: "b-1", preleveLe: "2026-11-06T07:00:00", jour: "2026-11-06", valeur: "<5", nombre: 5,
  statut: "FINAL" as const };

const DTO: LigneTempsDto = {
  patientId: "p-1", du: "2026-11-01", au: "2026-11-14",
  sejours: [SEJOUR],
  antibiotiques: [{ antimicrobien: { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" } },
    voie: "IV", debut: "2026-11-02", fin: "2026-11-04", commenceAvant: false, continueApres: true,
    jours: [{ jour: "2026-11-02", nombre: 3, quantiteTotale: 13.5, unite: "G" }] }],
  cultures: [{ resultatId: "r-1", specimen: { id: "s-1", code: null, libelles: null }, preleveLe: "2026-11-03T08:00:00",
    jourPrelevement: "2026-11-03",
    versions: [{ numero: 2, statut: "FINAL", recuLe: "2026-11-05T15:00:00Z", jourReception: "2026-11-05",
      organismes: [{ id: "o-1", code: "SAUR", libelles: { "fr-CA": "Staphylococcus aureus" } }] },
    { numero: 1, statut: "PRELIMINAIRE", recuLe: "2026-11-04T03:30:00Z", jourReception: "2026-11-03", organismes: [] }],
    isolats: [{ organisme: { id: "o-1", code: "SAUR" }, statut: "FINAL", version: 1,
      sensibilites: [{ antimicrobien: { code: "VANCO" }, interpretation: "S" }] }] }],
  analyses: [{ analyse: { id: "a-1", code: "CRP", libelles: { "fr-CA": "CRP" } }, mesures: [MESURE] }],
};

describe("versLigneTemps", () => {
  it("remet les facultatifs à null, les libellés absents à vide et les versions par numéro croissant", () => {
    // Act
    const ligne = versLigneTemps(DTO);

    // Assert
    expect(ligne.sejours).toEqual([{ id: "j-1", admisLe: "2026-10-30T09:00:00", jourAdmission: "2026-10-30", sortiLe: null, jourSortie: null }]);
    expect(ligne.antibiotiques[0]?.antimicrobien).toEqual({ id: null, code: "PIP-TAZO", abreviation: "PTZ",
      libelles: { "fr-CA": "Pipéracilline-tazobactam" } });
    expect(ligne.antibiotiques[0]?.continueApres).toBe(true);
    expect(ligne.cultures[0]?.specimen).toEqual({ id: "s-1", code: null, abreviation: null, libelles: {} });
    expect(ligne.cultures[0]?.versions.map((version) => version.statut)).toEqual(["PRELIMINAIRE", "FINAL"]);
    expect(ligne.cultures[0]?.isolats[0]?.sensibilites[0]).toEqual({ antimicrobien: { id: null, code: "VANCO", abreviation: null,
      libelles: {} }, interpretation: "S" });
    expect(ligne.analyses[0]?.mesures[0]?.unite).toBeNull();
  });

  it("garde la sortie et l'unité transmises", () => {
    // Arrange
    const dto: LigneTempsDto = { ...DTO, sejours: [{ ...SEJOUR, sortiLe: "2026-11-05T10:00:00", jourSortie: "2026-11-05" }],
      analyses: [{ analyse: { id: "a-1" }, mesures: [{ ...MESURE, unite: "mg/L" }] }] };

    // Act
    const ligne = versLigneTemps(dto);

    // Assert
    expect(ligne.sejours[0]?.jourSortie).toBe("2026-11-05");
    expect(ligne.analyses[0]?.mesures[0]?.unite).toBe("mg/L");
  });
});
