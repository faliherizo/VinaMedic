import { describe, expect, it } from "vitest";
import { versConnecteur, versMessage, versResultatRejeu } from "./mappeurIntegration";

describe("mappeurIntegration", () => {
  it("garde le type provincial transmis", () => {
    // Act
    const connecteur = versConnecteur({ id: "c", code: "C", nom: "N", systemeSource: "S", installationId: "i",
      typeDossier: "DOSSIER", typeProvincial: "NAM", actif: false });

    // Assert
    expect(connecteur).toMatchObject({ typeProvincial: "NAM", estActif: false });
  });

  it("donne un motif explicite à un message qui n'en porte pas", () => {
    // Act
    const message = versMessage({ id: "m", connecteurId: "c", controle: "M1", evenement: "A01", motif: null, recuLe: "t" });

    // Assert
    expect(message.motif).toBe("integration.motif-inconnu");
  });

  it("tient pour non rejouable un message sans indication de contenu conservé (antérieur à VM-04)", () => {
    // Act
    const message = versMessage({ id: "m", connecteurId: "c", controle: "M1", evenement: "A01", motif: null, recuLe: "t" });

    // Assert
    expect(message.estRejouable).toBe(false);
  });

  it("traduit un rejeu traité, sans motif, par un motif nul (VM-04)", () => {
    // Act
    const resultat = versResultatRejeu({ statut: "TRAITE", doublon: true });

    // Assert
    expect(resultat).toEqual({ statut: "TRAITE", motif: null, estDoublon: true });
  });

  it("garde le motif transmis", () => {
    // Act
    const message = versMessage({ id: "m", connecteurId: "c", controle: "M1", evenement: "A01",
      motif: "patient.identite.ambigue", recuLe: "t" });

    // Assert
    expect(message.motif).toBe("patient.identite.ambigue");
  });
});
