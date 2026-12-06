import { describe, expect, it } from "vitest";
import { criteresDepuisUrl, parametresDesCriteres } from "./criteresJournalAcces";

describe("criteresJournalAcces", () => {
  it("lit les critères de l'URL en ignorant une nature inconnue", () => {
    // Arrange
    const adresse = new URLSearchParams("nature=CONNEXION_REFUSEE&nature=INCONNUE&nature=DECONNEXION&sujet=jtremblay&debut=2026-12-01");

    // Act
    const criteres = criteresDepuisUrl(adresse);

    // Assert
    expect(criteres).toEqual({ natures: ["CONNEXION_REFUSEE", "DECONNEXION"], sujet: "jtremblay", debut: "2026-12-01", fin: "" });
  });

  it("rend des critères vides pour une URL sans filtre", () => {
    // Act
    const criteres = criteresDepuisUrl(new URLSearchParams());

    // Assert
    expect(criteres).toEqual({ natures: [], sujet: "", debut: "", fin: "" });
  });

  it("ne porte que les valeurs saisies, débarrassées de leurs espaces", () => {
    // Act
    const parametres = parametresDesCriteres({ natures: ["CONNEXION_REUSSIE", "DECONNEXION"], sujet: " jtremblay ", debut: "", fin: "2026-12-05" });

    // Assert
    expect(parametres.toString()).toBe("nature=CONNEXION_REUSSIE&nature=DECONNEXION&sujet=jtremblay&fin=2026-12-05");
  });
});
