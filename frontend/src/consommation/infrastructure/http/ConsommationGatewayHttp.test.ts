import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import { ConsommationGatewayHttp } from "./ConsommationGatewayHttp";

const VIDE = { du: "2026-07-01", au: "2026-07-10", regrouperPar: ["UNITE"], joursPresence: 22,
  total: { ddd: 0, dot: 0, lot: 0, administrations: 0, administrationsSansDdd: 0 },
  lignes: { elements: [], page: 2, taille: 10, total: 0, totalPages: 0 }, nonCalculables: [] };

const FENETRE = { du: "2026-07-01", au: "2026-07-05", lot: 0, molecules: [] };

describe("ConsommationGatewayHttp", () => {
  it("calcule avec les filtres en paramètres répétés, encodés, et la taille de page commune", async () => {
    // Arrange
    const chemin = "/api/v1/consommation/indicateurs?du=2026-07-01&au=2026-07-10&unite=a&unite=b+c&classeAtc=J01D&medecin=1234567&regrouperPar=UNITE&page=2"
      + "&taille=10";
    const http = new ClientHttpFactice({ [chemin]: () => VIDE });

    // Act
    const consommation = await new ConsommationGatewayHttp(http).calculer({ du: "2026-07-01", au: "2026-07-10", installations: [],
      unites: ["a", "b c"], molecules: [], classesAtc: ["J01D"], voies: [], medecins: ["1234567"], regrouperPar: ["UNITE"], page: 2 });

    // Assert
    expect(consommation).toMatchObject({ joursPresence: 22, lignes: { page: 2, total: 0 } });
  });

  it("lit les dimensions proposées aux filtres", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/consommation/dimensions": () => ({ installations: [], molecules: [], classesAtc: ["J01"],
      voies: ["IV"] }) });

    // Act
    const dimensions = await new ConsommationGatewayHttp(http).lireDimensions();

    // Assert
    expect(dimensions).toEqual({ installations: [], molecules: [], classesAtc: ["J01"], voies: ["IV"] });
  });

  it("lit les antibiotiques de l'usager autour de l'épisode, identifiant encodé", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/patients/p%2F2/antibiotiques-infection?episodeLe=2026-07-06&joursAvant=5&joursPendant=3":
      () => ({ episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3, avant: FENETRE, pendant: FENETRE }) });

    // Act
    const antibiotiques = await new ConsommationGatewayHttp(http).lireAntibiotiquesInfection("p/2",
      { episodeLe: "2026-07-06", joursAvant: 5, joursPendant: 3 });

    // Assert
    expect(antibiotiques).toMatchObject({ episodeLe: "2026-07-06", avant: FENETRE, pendant: FENETRE });
  });

  it("laisse passer le refus de l'API nommant le filtre", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/consommation/indicateurs?du=2026-07-01&au=2026-07-10&page=1&taille=10": () => {
      throw new ErreurApi(400, "commun.validation.invalide", [{ champ: "au", code: "consommation.periode.invalide" }]);
    } });

    // Act & Assert
    await expect(new ConsommationGatewayHttp(http).calculer({ du: "2026-07-01", au: "2026-07-10", installations: [], unites: [], molecules: [],
      classesAtc: [], voies: [], medecins: [], regrouperPar: [], page: 1 })).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "au" }] });
  });
});
