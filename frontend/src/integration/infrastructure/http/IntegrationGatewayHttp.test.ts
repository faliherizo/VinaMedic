import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { IntegrationGatewayHttp } from "./IntegrationGatewayHttp";

const INTEGRATION = "/api/v1/integration";
const CONNECTEUR = { id: "c", code: "C", nom: "N", systemeSource: "S", installationId: "i", typeDossier: "DOSSIER", actif: true };

function gateway() {
  const http = new ClientHttpFactice({
    [`${INTEGRATION}/connecteurs`]: (corps?: unknown) => (corps === undefined ? [CONNECTEUR] : { id: "c-2" }),
    [`${INTEGRATION}/connecteurs/c%2F1/desactivation`]: () => undefined,
    [`${INTEGRATION}/connecteurs/c%2F1/reactivation`]: () => undefined,
    [`${INTEGRATION}/exceptions?page=2&taille=10`]: () => ({ elements: [{ id: "m", connecteurId: "c", controle: "M1",
      evenement: "A01", motif: "integration.unite-inconnue", recuLe: "2026-11-02T13:30:00Z", estRejouable: true }], page: 2, taille: 10,
    total: 21, totalPages: 2 }),
    [`${INTEGRATION}/exceptions/m%2F1/rejeu`]: () => ({ statut: "EXCEPTION", motif: "pharmacie.administration.voie-sans-correspondance",
      doublon: false }),
    "/api/v1/installations": () => [{ id: "i", code: "HULL", nom: "Hull" }],
    [`${INTEGRATION}/ecouteurs`]: () => [{ connecteur: "C", port: 2575, chiffre: true, mutuel: false, aLEcoute: true, connexionsActives: 2,
      dernierMessage: "2026-11-20T15:04:05Z" }, { connecteur: "D", port: 2576, chiffre: false, mutuel: false, aLEcoute: false,
      connexionsActives: 0 }],
    "/api/v1/referentiels/types-identifiant": () => [{ code: "DOSSIER", estActif: true }, { code: "NAS", estActif: false }],
  });
  return { http, integration: new IntegrationGatewayHttp(http) };
}

describe("IntegrationGatewayHttp", () => {
  it("lit les connecteurs, les installations et les seuls types actifs", async () => {
    // Arrange
    const { integration } = gateway();

    // Act
    const [connecteurs, installations, types] = await Promise.all([integration.listerConnecteurs(),
      integration.listerInstallations(), integration.listerTypesIdentifiant()]);

    // Assert
    expect(connecteurs).toEqual([{ id: "c", code: "C", nom: "N", systemeSource: "S", installationId: "i", typeDossier: "DOSSIER",
      typeProvincial: null, estActif: true }]);
    expect(installations).toEqual([{ id: "i", code: "HULL", nom: "Hull" }]);
    expect(types).toEqual(["DOSSIER"]);
  });

  it("crée un connecteur sans transmettre les champs vides", async () => {
    // Arrange
    const { http, integration } = gateway();

    // Act
    const id = await integration.creerConnecteur({ code: " C ", nom: "N", systemeSource: "S", installationId: "i",
      typeDossier: "DOSSIER", typeProvincial: "" });

    // Assert
    expect(id).toBe("c-2");
    expect(http.appels.at(-1)?.corps).toEqual({ code: "C", nom: "N", systemeSource: "S", installationId: "i",
      typeDossier: "DOSSIER" });
  });

  it("désactive puis réactive un connecteur en échappant son identifiant", async () => {
    // Arrange
    const { http, integration } = gateway();

    // Act
    await Promise.all([integration.changerEtat("c/1", false), integration.changerEtat("c/1", true)]);

    // Assert
    expect(http.appels.map((appel) => appel.chemin)).toEqual([`${INTEGRATION}/connecteurs/c%2F1/desactivation`,
      `${INTEGRATION}/connecteurs/c%2F1/reactivation`]);
  });

  it("lit les écouteurs MLLP, dernier message absent rendu nul (ST-15)", async () => {
    // Arrange
    const { integration } = gateway();

    // Act
    const ecouteurs = await integration.listerEcouteurs();

    // Assert
    expect(ecouteurs).toEqual([{ connecteur: "C", port: 2575, estChiffre: true, estMutuel: false, estALEcoute: true, connexionsActives: 2,
      dernierMessage: "2026-11-20T15:04:05Z" }, { connecteur: "D", port: 2576, estChiffre: false, estMutuel: false, estALEcoute: false,
      connexionsActives: 0, dernierMessage: null }]);
  });

  it("lit une page de messages en exception", async () => {
    // Arrange
    const { integration } = gateway();

    // Act
    const page = await integration.listerExceptions(2);

    // Assert
    expect(page).toEqual({ elements: [{ id: "m", connecteurId: "c", controle: "M1", evenement: "A01",
      motif: "integration.unite-inconnue", recuLe: "2026-11-02T13:30:00Z", estRejouable: true }], page: 2, totalPages: 2, total: 21 });
  });

  it("rejoue un message en exception en échappant son identifiant (VM-04)", async () => {
    // Arrange
    const { http, integration } = gateway();

    // Act
    const resultat = await integration.rejouer("m/1");

    // Assert
    expect(http.appels.at(-1)?.chemin).toBe(`${INTEGRATION}/exceptions/m%2F1/rejeu`);
    expect(resultat).toEqual({ statut: "EXCEPTION", motif: "pharmacie.administration.voie-sans-correspondance", estDoublon: false });
  });

  it("charge un lot de migration et lit l'historique des rapports (ST-10)", async () => {
    // Arrange
    const rapport = { id: "l-1", connecteur: "C", chargeLe: "2026-11-18T13:00:00Z", lus: 2, traites: 1, sansEffet: 0, doublons: 0, rejetes: 1,
      tauxRejet: 50, causes: [] };
    const http = new ClientHttpFactice({
      [`${INTEGRATION}/connecteurs/C%2F1/lots`]: () => rapport,
      [`${INTEGRATION}/lots?page=1&taille=10`]: () => ({ elements: [rapport], page: 1, totalPages: 1, total: 1 }),
    });
    const integration = new IntegrationGatewayHttp(http);

    // Act
    const [charge, page] = await Promise.all([integration.chargerLot("C/1", "MSH|..."), integration.listerLots(1)]);

    // Assert
    expect(charge).toEqual(rapport);
    expect(page.total).toBe(1);
    expect(http.appels[0]?.corps).toEqual({ contenu: "MSH|..." });
  });
});

