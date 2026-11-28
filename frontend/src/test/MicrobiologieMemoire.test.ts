import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { Antibiogramme } from "../microbiologie/domaine/modele/Antibiogramme";
import { MicrobiologieMemoire } from "./MicrobiologieMemoire";

const ANTIBIOGRAMMES: readonly Antibiogramme[] = Array.from({ length: 11 }, (_inutile, rang) => ({
  id: `a-${String(rang)}`, resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: String(rang + 1), versions: [] }));

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas. */
describe("MicrobiologieMemoire", () => {
  it("découpe en pages de dix, dernière page comprise", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire({ "p-1": ANTIBIOGRAMMES });

    // Act
    const page = await microbiologie.listerAntibiogrammes("p-1", 2);

    // Assert
    expect(page).toMatchObject({ page: 2, totalPages: 2, total: 11 });
    expect(page.elements.map((element) => element.id)).toEqual(["a-10"]);
  });

  it("refuse une page hors bornes en nommant le champ", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act & Assert
    await expect(microbiologie.listerAntibiogrammes("p-1", 0)).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "page" }] });
  });

  it("tient pour introuvable un usager déclaré inconnu", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();
    microbiologie.patientsInconnus.add("p-9");

    // Act & Assert
    await expect(microbiologie.listerAntibiogrammes("p-9", 1)).rejects.toEqual(new ErreurApi(404, "microbiologie.patient-introuvable"));
  });
});
