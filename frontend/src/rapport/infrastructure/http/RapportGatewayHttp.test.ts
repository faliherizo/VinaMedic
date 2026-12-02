import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { CriteresRapport, SaisieModeleRapport } from "../../domaine/modele/Rapport";
import type { ModeleRapportDto } from "../dto/RapportDto";
import { RapportGatewayHttp } from "./RapportGatewayHttp";

const CRITERES: CriteresRapport = { type: "INTERVENTIONS", du: "2026-06-01", au: "2026-06-30", filtres: { types: ["ARRET"] }, regroupement: "" };
const DEMANDE = { type: "INTERVENTIONS", du: "2026-06-01", au: "2026-06-30", filtres: { types: ["ARRET"] }, regroupement: null,
  joursGlissants: null };
const GLISSANT: ModeleRapportDto = { id: "m-1", code: "C-7J", libelles: { "fr-CA": "Conso" }, type: "CONSOMMATION", filtres: {},
  regroupement: "MOLECULE", du: null, au: null, joursGlissants: 7, version: 3 };
const SAISIE: SaisieModeleRapport = { code: "C-7J", libelles: { "fr-CA": "Conso" }, type: "CONSOMMATION", filtres: {}, regroupement: "MOLECULE",
  periode: { joursGlissants: 7 } };

describe("RapportGatewayHttp (VM-15)", () => {
  it("lit le catalogue des types", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/types": () => [{ type: "ALERTES", filtres: ["regles"], regroupements: ["REGLE"] }] });

    // Act
    const types = await new RapportGatewayHttp(http).listerTypes();

    // Assert
    expect(types).toEqual([{ type: "ALERTES", filtres: ["regles"], regroupements: ["REGLE"] }]);
  });

  it("exécute un rapport ad hoc, regroupement par défaut envoyé nul, et type ses colonnes", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/executions": () => ({ type: "INTERVENTIONS",
      colonnes: [{ code: "type", nature: "TEXTE" }, { code: "nombre", nature: "NOMBRE" }, { code: "inconnue", nature: "AUTRE" }],
      lignes: [["Arrêt", "1", "x"]], syntheses: [{ code: "consommation-resistance", points: 2 }, { code: "consommation-evenements",
        valeur: "0.8", points: 5 }] }) });

    // Act
    const tableau = await new RapportGatewayHttp(http).executer(CRITERES);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/rapport/executions", corps: DEMANDE }]);
    expect(tableau.colonnes.map((colonne) => colonne.nature)).toEqual(["TEXTE", "NOMBRE", "TEXTE"]);
    expect(tableau.syntheses).toEqual([{ code: "consommation-resistance", valeur: null, points: 2 },
      { code: "consommation-evenements", valeur: "0.8", points: 5 }]);
  });

  it("exporte le rapport dans le format demandé", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/exports?format=xlsx": () => "contenu" });

    // Act
    await new RapportGatewayHttp(http).exporter({ ...CRITERES, regroupement: "TYPE_RESULTAT" }, "xlsx");

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/rapport/exports?format=xlsx", corps: { ...DEMANDE, regroupement: "TYPE_RESULTAT" } }]);
  });

  it("lit les valeurs proposées à un filtre, son nom encodé dans le chemin (VM-15b)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/filtres/classes%20Atc/valeurs": () => [{ valeur: "J01D",
      libelles: { "fr-CA": "J01D" } }] });

    // Act
    const valeurs = await new RapportGatewayHttp(http).listerValeursFiltre("classes Atc");

    // Assert
    expect(valeurs).toEqual([{ valeur: "J01D", libelles: { "fr-CA": "J01D" } }]);
  });

  it("exporte un modèle par son identifiant, sans critères dans le corps (VM-15b)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/modeles/m%2F1/export?format=pdf": () => "contenu" });

    // Act
    await new RapportGatewayHttp(http).exporterModele("m/1", "pdf");

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/rapport/modeles/m%2F1/export?format=pdf", corps: undefined }]);
  });

  it("lit les modèles, période glissante ou fixe", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/modeles": () => [GLISSANT,
      { ...GLISSANT, id: "m-2", regroupement: null, du: "2026-01-01", au: "2026-03-31", joursGlissants: null }] });

    // Act
    const modeles = await new RapportGatewayHttp(http).listerModeles();

    // Assert
    expect(modeles.map((modele) => [modele.periode, modele.regroupement])).toEqual([[{ joursGlissants: 7 }, "MOLECULE"],
      [{ du: "2026-01-01", au: "2026-03-31" }, ""]]);
    expect(modeles[0]?.version).toBe(3);
  });

  it("lit une période fixe incomplète comme vide", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/modeles": () => [{ ...GLISSANT, joursGlissants: null }] });

    // Act
    const modeles = await new RapportGatewayHttp(http).listerModeles();

    // Assert
    expect(modeles[0]?.periode).toEqual({ du: "", au: "" });
  });

  it("crée puis modifie un modèle sur sa version lue, et en exécute un", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/rapport/modeles": () => undefined, "PUT /api/v1/rapport/modeles/m-1": () => undefined,
      "/api/v1/rapport/modeles/m-1/execution": () => ({ type: "CONSOMMATION", colonnes: [], lignes: [] }) });
    const gateway = new RapportGatewayHttp(http);
    await gateway.creerModele(SAISIE);
    await gateway.modifierModele("m-1", { ...SAISIE, periode: { du: "2026-01-01", au: "2026-03-31" } }, 3);

    // Act
    const tableau = await gateway.executerModele("m-1");

    // Assert
    const corps = { code: "C-7J", libelles: { "fr-CA": "Conso" }, type: "CONSOMMATION", filtres: {}, regroupement: "MOLECULE" };
    expect(http.appels).toEqual([{ chemin: "/api/v1/rapport/modeles", corps: { ...corps, du: null, au: null, joursGlissants: 7 } },
      { chemin: "PUT /api/v1/rapport/modeles/m-1", corps: { ...corps, du: "2026-01-01", au: "2026-03-31", joursGlissants: null }, version: 3 },
      { chemin: "/api/v1/rapport/modeles/m-1/execution" }]);
    expect(tableau.type).toBe("CONSOMMATION");
  });
});
