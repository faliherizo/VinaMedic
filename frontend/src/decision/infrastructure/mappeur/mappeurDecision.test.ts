import { describe, expect, it } from "vitest";
import { AUCUN_FILTRE } from "../../domaine/regle/alertes";
import { versRequeteAlertes, versTextes } from "./mappeurDecision";

describe("mappeur du dépistage", () => {
  it("n'envoie que la page et la taille sans filtre posé", () => {
    // Act
    const requete = versRequeteAlertes(AUCUN_FILTRE, 1, 10);

    // Assert
    expect(requete).toBe("page=1&taille=10");
  });

  it("envoie le français seul quand l'anglais n'est pas saisi", () => {
    // Act
    const textes = versTextes(" Durée ", "");

    // Assert
    expect(textes).toEqual({ "fr-CA": "Durée" });
  });
});
