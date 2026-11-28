import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { MicrobiologieGatewayHttp } from "./MicrobiologieGatewayHttp";

const CUMULS = "/api/v1/microbiologie/antibiogrammes-cumules";
const FILTRES = { du: "2026-01-01", au: "2026-06-30", installation: [], unite: ["u-1", "u-2"], typeSpecimen: [], organisme: [],
  antimicrobien: ["PIP-TAZO"], classeAtc: [] };
const CUMUL = { du: "2026-01-01", au: "2026-06-30", seuilMinimal: 30, versionParametres: 0, premiersIsolats: 0, organismes: [],
  antimicrobiens: [], cases: [] };
const PAGE = { elements: [{ id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [] }],
  page: 2, taille: 10, total: 11, totalPages: 2 };

describe("MicrobiologieGatewayHttp", () => {
  it("lit une page des antibiogrammes de l'usager, identifiant encodé, taille de page commune", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p%2F1/antibiogrammes?page=2&taille=10": () => PAGE });

    // Act
    const page = await new MicrobiologieGatewayHttp(http).listerAntibiogrammes("p/1", 2);

    // Assert
    expect(page).toEqual({ elements: [{ id: "a-1", resultatId: "r-1", identifiantSource: "L-1", numeroIsolat: "1", versions: [] }],
      page: 2, totalPages: 2, total: 11 });
  });

  it("laisse passer le refus de l'API (usager introuvable)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p-9/antibiogrammes?page=1&taille=10": () => {
      throw new ErreurApi(404, "microbiologie.patient-introuvable");
    } });

    // Act & Assert
    await expect(new MicrobiologieGatewayHttp(http).listerAntibiogrammes("p-9", 1)).rejects.toMatchObject({ statut: 404 });
  });

  it("calcule l'antibiogramme cumulé, valeurs multiples répétées sous le même nom (EF-04)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CUMULS}?du=2026-01-01&au=2026-06-30&unite=u-1&unite=u-2&antimicrobien=PIP-TAZO`]: () => CUMUL });

    // Act
    const cumul = await new MicrobiologieGatewayHttp(http).calculerAntibiogrammeCumule(FILTRES);

    // Assert
    expect(cumul).toEqual(CUMUL);
  });

  it("exporte le même calcul dans le format demandé", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CUMULS}/export?format=xlsx&du=2026-01-01&au=2026-06-30&unite=u-1&unite=u-2&antimicrobien=PIP-TAZO`]:
      () => "contenu" });

    // Act
    const fichier = await new MicrobiologieGatewayHttp(http).exporterAntibiogrammeCumule(FILTRES, "xlsx");

    // Assert
    expect(fichier.nom).toBe("export?format=xlsx&du=2026-01-01&au=2026-06-30&unite=u-1&unite=u-2&antimicrobien=PIP-TAZO");
  });

  it("lit les options des filtres", async () => {
    // Arrange
    const http = new ClientHttpFactice({ [`${CUMULS}/options`]: () => ({ installations: [], unites: [], typesSpecimen: [], organismes: [],
      antimicrobiens: [], classesAtc: ["J01XA"] }) });

    // Act
    const options = await new MicrobiologieGatewayHttp(http).lireOptionsCumul();

    // Assert
    expect(options.classesAtc).toEqual(["J01XA"]);
  });

  it("lit les paramètres et leur version", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/microbiologie/parametres-cumul": () => ({ seuilMinimal: 30, specimensDepistage: [],
      version: 0, specimens: [] }) });

    // Act
    const parametres = await new MicrobiologieGatewayHttp(http).lireParametresCumul();

    // Assert
    expect(parametres).toEqual({ seuilMinimal: 30, specimensDepistage: [], version: 0, specimens: [] });
  });

  it("définit les paramètres sur la version lue (If-Match)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/microbiologie/parametres-cumul": () => undefined });

    // Act
    await new MicrobiologieGatewayHttp(http).definirParametresCumul({ seuilMinimal: 3, specimensDepistage: ["s-1"] }, 2);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/microbiologie/parametres-cumul",
      corps: { seuilMinimal: 3, specimensDepistage: ["s-1"] }, version: 2 }]);
  });
});
