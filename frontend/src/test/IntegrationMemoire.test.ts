import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { Connecteur, MessageEnException } from "../integration/domaine/modele/Integration";
import { IntegrationMemoire } from "./IntegrationMemoire";

const CONNECTEUR: Connecteur = { id: "c-1", code: "GESPHARX", nom: "GespharX", systemeSource: "GESPHARX", installationId: "i-1",
  typeDossier: "DOSSIER", typeProvincial: null, estActif: true };
const MESSAGE: MessageEnException = { id: "m-1", connecteurId: "c-1", controle: "GX-1", evenement: "RAS",
  motif: "pharmacie.administration.medicament-sans-correspondance", recuLe: "2026-11-27T15:15:00Z", estRejouable: true };

/** La doublure refuse le rejeu comme l'API (VM-04, CA-5), y compris dans les cas que les écrans n'atteignent pas. */
describe("IntegrationMemoire — rejeu", () => {
  it("tient pour introuvable un message inconnu", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CONNECTEUR], [MESSAGE]);

    // Act & Assert
    await expect(integration.rejouer("m-inconnu")).rejects.toEqual(new ErreurApi(404, "integration.message.introuvable"));
  });

  it("refuse un message dont le contenu n'a pas été conservé", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CONNECTEUR], [{ ...MESSAGE, estRejouable: false }]);

    // Act & Assert
    await expect(integration.rejouer("m-1")).rejects.toEqual(new ErreurApi(409, "integration.message.contenu-non-conserve"));
  });

  it("refuse un second rejeu d'un message déjà traité", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CONNECTEUR], [MESSAGE]);
    await integration.rejouer("m-1");

    // Act & Assert
    await expect(integration.rejouer("m-1")).rejects.toEqual(new ErreurApi(409, "integration.message.non-rejouable"));
  });

  it("garde en file un message resté en exception, avec son nouveau motif", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CONNECTEUR], [MESSAGE, { ...MESSAGE, id: "m-2" }]);
    integration.issueRejeu = { statut: "EXCEPTION", motif: "pharmacie.administration.unite-sans-correspondance", estDoublon: false };
    await integration.rejouer("m-1");

    // Act
    const page = await integration.listerExceptions(1);

    // Assert
    expect(page.elements.map((message) => message.motif)).toEqual(["pharmacie.administration.unite-sans-correspondance",
      "pharmacie.administration.medicament-sans-correspondance"]);
  });

  it("garde le motif d'un message resté en exception sans motif nouveau", async () => {
    // Arrange
    const integration = new IntegrationMemoire([CONNECTEUR], [MESSAGE]);
    integration.issueRejeu = { statut: "EXCEPTION", motif: null, estDoublon: false };
    await integration.rejouer("m-1");

    // Act
    const page = await integration.listerExceptions(1);

    // Assert
    expect(page.elements[0]?.motif).toBe("pharmacie.administration.medicament-sans-correspondance");
  });
});
