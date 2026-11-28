import { describe, expect, it } from "vitest";
import type { AntibiogrammeDto, VersionAntibiogrammeDto } from "../dto/AntibiogrammeDto";
import { versAntibiogramme, versPageAntibiogrammes } from "./mappeurMicrobiologie";

const COMPLETE: VersionAntibiogrammeDto = {
  numero: 2, statut: "FINAL", organisme: { id: "o-1", code: "MRSA", libelles: { "fr-CA": "SARM", "en-CA": "MRSA" } },
  typeSpecimenId: "t-1", sejourId: "s-1", preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-03T13:00:00Z",
  sensibilites: [{ antimicrobien: { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" } },
    interpretation: "S", valeur: "<=0.5", unite: "mg/L", methode: "MIC" }],
};
/** Champs facultatifs absents du JSON quand ils sont vides (contrat VM-05 §5). */
const MINIMALE: VersionAntibiogrammeDto = {
  numero: 1, statut: "PRELIMINAIRE", organisme: { id: "o-retire" }, typeSpecimenId: "t-1", preleveLe: "2026-11-02T07:00:00",
  recuLe: "2026-11-02T13:00:00Z", sensibilites: [{ antimicrobien: { code: "VANCO", libelles: { "fr-CA": "Vancomycine" } }, interpretation: "R" }],
};
const DTO: AntibiogrammeDto = { id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [COMPLETE, MINIMALE] };

describe("mappeurMicrobiologie", () => {
  it("rend nuls les champs absents et remet les versions par numéro croissant", () => {
    // Act
    const antibiogramme = versAntibiogramme(DTO);

    // Assert
    expect(antibiogramme).toEqual({ id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [
      { numero: 1, statut: "PRELIMINAIRE", organisme: { id: "o-retire", code: null, libelles: {} }, typeSpecimenId: "t-1", sejourId: null,
        preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-02T13:00:00Z", sensibilites: [{ antimicrobien: { code: "VANCO", abreviation: null,
          libelles: { "fr-CA": "Vancomycine" } }, interpretation: "R", valeur: null, unite: null, methode: null }] },
      { numero: 2, statut: "FINAL", organisme: { id: "o-1", code: "MRSA", libelles: { "fr-CA": "SARM", "en-CA": "MRSA" } },
        typeSpecimenId: "t-1", sejourId: "s-1", preleveLe: "2026-11-02T07:00:00", recuLe: "2026-11-03T13:00:00Z",
        sensibilites: [{ antimicrobien: { code: "PIP-TAZO", abreviation: "PTZ", libelles: { "fr-CA": "Pipéracilline-tazobactam" } },
          interpretation: "S", valeur: "<=0.5", unite: "mg/L", methode: "MIC" }] },
    ] });
  });

  it("garde la position de la page, sans la taille demandée", () => {
    // Act
    const page = versPageAntibiogrammes({ elements: [DTO], page: 2, taille: 10, total: 11, totalPages: 2 });

    // Assert
    expect(page).toMatchObject({ page: 2, totalPages: 2, total: 11 });
    expect(page.elements.map((element) => element.id)).toEqual(["a-1"]);
  });
});
