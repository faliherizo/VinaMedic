import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { Antibiogramme } from "../microbiologie/domaine/modele/Antibiogramme";
import { MicrobiologieMemoire } from "./MicrobiologieMemoire";

const AUCUN = { installation: [], unite: [], typeSpecimen: [], organisme: [], antimicrobien: [], classeAtc: [] };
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

  it.each([
    [{ du: "", au: "2026-06-30" }, "du", "commun.validation.obligatoire"],
    [{ du: "2026-01-01", au: "" }, "au", "commun.validation.obligatoire"],
    [{ du: "2026-06-30", au: "2026-01-01" }, "au", "microbiologie.cumul.periode-invalide"],
  ])("refuse la période %o comme l'API", async (periode, champ, code) => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act & Assert
    await expect(microbiologie.calculerAntibiogrammeCumule({ ...AUCUN, ...periode })).rejects.toMatchObject({ statut: 400,
      erreurs: [{ champ, code }] });
  });

  it("refuse l'export d'une période incomplète", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act & Assert
    await expect(microbiologie.exporterAntibiogrammeCumule({ ...AUCUN, du: "", au: "" }, "csv")).rejects.toMatchObject({ statut: 400 });
  });

  it("nomme le fichier exporté d'après la période et le format", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act
    const fichier = await microbiologie.exporterAntibiogrammeCumule({ ...AUCUN, du: "2026-01-01", au: "2026-06-30" }, "xlsx");

    // Assert
    expect(fichier.nom).toBe("antibiogramme-cumule_2026-01-01_2026-06-30.xlsx");
  });

  it.each([[0], [1.5]])("refuse le seuil %d en nommant le champ", async (seuilMinimal) => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act & Assert
    await expect(microbiologie.definirParametresCumul({ seuilMinimal, specimensDepistage: [] }, 0)).rejects.toMatchObject({ statut: 400,
      erreurs: [{ champ: "seuilMinimal", code: "microbiologie.cumul.seuil-invalide" }] });
  });

  it("refuse une écriture sur une version dépassée (409)", async () => {
    // Arrange
    const microbiologie = new MicrobiologieMemoire();

    // Act & Assert
    await expect(microbiologie.definirParametresCumul({ seuilMinimal: 30, specimensDepistage: [] }, 5)).rejects.toMatchObject({ statut: 409 });
  });
});
