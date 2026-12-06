import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ParcoursGatewayHttp } from "./ParcoursGatewayHttp";

const SEJOUR = { id: "s-1", installationId: "i-hull", numeroVisite: "V-1", admisLe: "2026-11-02T08:30:00", uniteCouranteId: "u-med",
  mouvements: [{ uniteId: "u-urg", debut: "2026-11-02T08:30:00", nature: "ADMISSION" },
    { uniteId: "u-med", debut: "2026-11-03T10:00:00", nature: "TRANSFERT", annuleLe: null },
    { uniteId: "u-retiree", debut: "2026-11-04T10:00:00", nature: "TRANSFERT", annuleLe: "2026-11-04T11:00:00" }] };

function gateway(sejours: readonly unknown[]) {
  const http = new ClientHttpFactice({
    "/api/v1/patients/p%2F1/sejours": () => sejours,
    "/api/v1/installations": () => [{ id: "i-hull", code: "HULL", nom: "Hull" }],
    "/api/v1/installations/i-hull/unites": () => [{ id: "u-urg", code: "URG", nom: "Urgence" }, { id: "u-med", code: "MED", nom: "Médecine" }],
    "/api/v1/installations/i-autre/unites": () => [],
  });
  return { http, parcours: new ParcoursGatewayHttp(http) };
}

describe("ParcoursGatewayHttp", () => {
  it("libelle les installations et les unités des séjours", async () => {
    // Arrange
    const { parcours } = gateway([SEJOUR]);

    // Act
    const sejours = await parcours.listerSejours("p/1");

    // Assert
    expect(sejours).toEqual([{ id: "s-1", installation: "HULL — Hull", numeroVisite: "V-1", admisLe: "2026-11-02T08:30:00",
      sortiLe: null, uniteCourante: "MED — Médecine", mouvements: [
        { unite: "URG — Urgence", debut: "2026-11-02T08:30:00", nature: "ADMISSION", annuleLe: null },
        { unite: "MED — Médecine", debut: "2026-11-03T10:00:00", nature: "TRANSFERT", annuleLe: null },
        { unite: "u-retiree", debut: "2026-11-04T10:00:00", nature: "TRANSFERT", annuleLe: "2026-11-04T11:00:00" }],
      clinique: { medecin: null, specialite: null, raison: null, diagnostic: null } }]);
  });

  it("garde l'identifiant d'une installation hors de la liste et l'absence d'unité courante après la sortie", async () => {
    // Arrange
    const { parcours } = gateway([{ ...SEJOUR, installationId: "i-autre", sortiLe: "2026-11-05T11:30:00", uniteCouranteId: null }]);

    // Act
    const [sejour] = await parcours.listerSejours("p/1");

    // Assert
    expect(sejour).toMatchObject({ installation: "i-autre", sortiLe: "2026-11-05T11:30:00", uniteCourante: null });
  });

  it("ne lit aucun libellé pour un patient sans séjour", async () => {
    // Arrange
    const { http, parcours } = gateway([]);

    // Act
    const sejours = await parcours.listerSejours("p/1");

    // Assert
    expect(sejours).toEqual([]);
    expect(http.appels).toHaveLength(1);
  });

  it("lit la liste paginée des séjours d'une installation sans transmettre les critères vides (ST-16 a)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/parcours/sejours?installationId=i-1&debut=2026-10-01&fin=2026-11-30&dureeMin=2&tri=-duree&page=1&taille=10": () => ({
        elements: [{ id: "s", patientId: "p", numeroVisite: "V-1", admisLe: "2026-11-02T08:00:00", dureeJours: 3 }],
        page: 1, totalPages: 1, total: 1 }),
    });

    // Act
    const page = await new ParcoursGatewayHttp(http).listerSejoursInstallation({ installationId: "i-1", debut: "2026-10-01",
      fin: "2026-11-30", specialite: "", medecin: "", dureeMin: "2", dureeMax: "", sexe: "", ageMin: "", ageMax: "", raison: "", tri: "-duree", page: 1 });

    // Assert
    expect(page).toEqual({ page: 1, totalPages: 1, total: 1, elements: [{ id: "s", patientId: "p", numeroVisite: "V-1",
      admisLe: "2026-11-02T08:00:00", sortiLe: null, dureeJours: 3, clinique: { medecin: null, specialite: null, raison: null, diagnostic: null },
      profil: { sexe: null, age: null } }] });
  });

  it("transmet le sexe et les âges, et lit le profil à l'admission (ST-20)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/parcours/sejours?installationId=i-1&debut=2026-10-01&fin=2026-11-30&sexe=F&ageMin=65&ageMax=90&tri=-age&page=1&taille=10": () => ({
        elements: [{ id: "s", patientId: "p", numeroVisite: "V-1", admisLe: "2026-11-02T08:00:00", dureeJours: 3, profil: { sexe: "F", age: 86 } }],
        page: 1, totalPages: 1, total: 1 }),
    });

    // Act
    const page = await new ParcoursGatewayHttp(http).listerSejoursInstallation({ installationId: "i-1", debut: "2026-10-01",
      fin: "2026-11-30", specialite: "", medecin: "", dureeMin: "", dureeMax: "", sexe: "F", ageMin: "65", ageMax: "90", raison: "", tri: "-age", page: 1 });

    // Assert
    expect(page.elements[0]?.profil).toEqual({ sexe: "F", age: 86 });
  });

  it("ne propose que les installations actives", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/installations": () => [{ id: "a", code: "A", nom: "A", estActive: true },
      { id: "b", code: "B", nom: "B", estActive: false }] });

    // Act
    const installations = await new ParcoursGatewayHttp(http).listerInstallations();

    // Assert
    expect(installations).toEqual([{ id: "a", code: "A", nom: "A" }]);
  });

  it("calcule les réadmissions avec les seuls critères saisis, taux absent rendu null (ST-18)", async () => {
    // Arrange
    const http = new ClientHttpFactice({
      "/api/v1/parcours/readmissions?installationId=i-1&debut=2026-11-01&fin=2026-11-30&page=1&taille=10": () => ({ sejoursIndex: 0,
        readmissions: 0, delaiJours: 30, elements: [], page: 1, totalPages: 0, total: 0 }),
      "/api/v1/parcours/readmissions?installationId=i-1&debut=2026-11-01&fin=2026-11-30&delaiJours=60&page=1&taille=10": () => ({ sejoursIndex: 2,
        readmissions: 1, taux: 50, delaiJours: 60, page: 1, totalPages: 1, total: 1, elements: [{ sejourIndex: "s", visiteIndex: "V-1",
          sortiLe: "2026-11-05T10:00:00", patientId: "p", sejourReadmission: "r", installationReadmission: "i-2", readmisLe: "2026-11-17T08:00:00",
          joursEcart: 12 }, { sejourIndex: "s2", visiteIndex: "V-2", sortiLe: "2026-11-06T10:00:00", patientId: "p2", readmisLe: "2026-11-20T08:00:00",
          joursEcart: 14 }] }),
    });
    const gateway = new ParcoursGatewayHttp(http);
    const criteres = { installationId: "i-1", debut: "2026-11-01", fin: "2026-11-30", delaiJours: "", page: 1 };

    // Act
    const [sansSortie, avecReadmission] = await Promise.all([gateway.calculerReadmissions(criteres),
      gateway.calculerReadmissions({ ...criteres, delaiJours: "60" })]);

    // Assert
    expect(sansSortie.taux).toBeNull();
    expect(avecReadmission).toEqual({ sejoursIndex: 2, readmissions: 1, taux: 50, delaiJours: 60, page: 1, totalPages: 1, total: 1,
      elements: [{ sejourIndex: "s", visiteIndex: "V-1", sortiLe: "2026-11-05T10:00:00", patientId: "p", installationReadmission: "i-2",
        readmisLe: "2026-11-17T08:00:00", joursEcart: 12 }, { sejourIndex: "s2", visiteIndex: "V-2", sortiLe: "2026-11-06T10:00:00", patientId: "p2",
        installationReadmission: null, readmisLe: "2026-11-20T08:00:00", joursEcart: 14 }] });
  });
});
