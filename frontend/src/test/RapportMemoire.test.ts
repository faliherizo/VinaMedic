import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { CriteresRapport, ModeleRapport, SaisieModeleRapport } from "../rapport/domaine/modele/Rapport";
import { RapportMemoire } from "./RapportMemoire";

const CRITERES: CriteresRapport = { type: "INTERVENTIONS", du: "2026-06-01", au: "2026-06-30", filtres: {}, regroupement: "" };
const MODELE: ModeleRapport = { id: "modele-1", code: "ZETA", libelles: { "fr-CA": "Interventions" }, type: "INTERVENTIONS", filtres: {},
  regroupement: "", periode: { joursGlissants: 7 }, version: 0 };
const SAISIE: SaisieModeleRapport = { code: "ALPHA", libelles: { "fr-CA": "Conso" }, type: "CONSOMMATION", filtres: {}, regroupement: "",
  periode: { joursGlissants: 30 } };

async function refus(promesse: Promise<unknown>): Promise<string> {
  return promesse.then(() => "aucun refus", (erreur: unknown) => (erreur instanceof ErreurApi ? `${String(erreur.statut)} ${erreur.code}`
    : String(erreur)));
}

describe("doublure des rapports (VM-15) : règles observables de l'API", () => {
  it("refuse un filtre que le type n'admet pas, et un rapport trop volumineux", async () => {
    // Arrange
    const rapports = new RapportMemoire();

    // Act
    const filtre = await refus(rapports.executer({ ...CRITERES, filtres: { regles: ["R1"] } }));

    // Assert
    expect(filtre).toBe("400 commun.validation.invalide");
    expect(await refus(rapports.executer({ ...CRITERES, type: "INCONNU", filtres: { types: ["A"] } }))).toBe("400 commun.validation.invalide");
    rapports.estEnPanne = true;
    expect(await refus(rapports.executer(CRITERES))).toBe("422 rapport.volume-depasse");
  });

  it("refuse un organisme illisible sur son champ, et une période de modèle hors bornes ou inversée", async () => {
    // Arrange
    const rapports = new RapportMemoire([MODELE]);

    // Act
    const organisme = await refus(rapports.executer({ ...CRITERES, type: "RESISTANCE", filtres: { organismes: ["pas-un-uuid"] } }));

    // Assert
    expect(organisme).toBe("400 commun.validation.invalide");
    expect(await refus(rapports.executer({ ...CRITERES, type: "RESISTANCE",
      filtres: { organismes: ["0e000000-0000-4000-8000-0000000000e1"] } }))).toBe("aucun refus");
    expect(await refus(rapports.creerModele({ ...SAISIE, periode: { joursGlissants: 400 } }))).toBe("400 commun.validation.invalide");
    expect(await refus(rapports.creerModele({ ...SAISIE, periode: { joursGlissants: 0 } }))).toBe("400 commun.validation.invalide");
    expect(await refus(rapports.modifierModele("modele-1", { ...SAISIE, periode: { du: "2026-06-30", au: "2026-06-01" } }, 0)))
      .toBe("400 commun.validation.invalide");
    expect(await refus(rapports.creerModele({ ...SAISIE, periode: { du: "2026-06-01", au: "2026-06-30" } }))).toBe("aucun refus");
  });

  it("rend un tableau vide pour un type sans données", async () => {
    // Act
    const tableau = await new RapportMemoire().executer({ ...CRITERES, type: "ALERTES" });

    // Assert
    expect(tableau.lignes).toEqual([]);
  });

  it("exporte et retient chaque export, sauf en panne", async () => {
    // Arrange
    const rapports = new RapportMemoire();

    // Act
    const fichier = await rapports.exporter(CRITERES, "csv");

    // Assert
    expect(fichier.nom).toBe("rapport-interventions.csv");
    expect(rapports.exports).toEqual([{ criteres: CRITERES, format: "csv" }]);
    rapports.estExportEnPanne = true;
    expect(await refus(rapports.exporter(CRITERES, "pdf"))).toBe("422 rapport.volume-depasse");
  });

  it("crée des modèles listés par code, refuse un code mal formé ou pris", async () => {
    // Arrange
    const rapports = new RapportMemoire([MODELE]);

    // Act
    await rapports.creerModele(SAISIE);

    // Assert
    expect((await rapports.listerModeles()).map((modele) => modele.code)).toEqual(["ALPHA", "ZETA"]);
    expect(await refus(rapports.creerModele({ ...SAISIE, code: "bas" }))).toBe("400 commun.validation.invalide");
    expect(await refus(rapports.creerModele(SAISIE))).toBe("409 rapport.modele.code-existant");
    rapports.estEnPanne = true;
    expect(await refus(rapports.listerModeles())).toBe("500 commun.erreur-interne");
    expect(await refus(rapports.listerTypes())).toBe("500 commun.erreur-interne");
  });

  it("modifie un modèle sur sa version lue seulement, sans changer son code", async () => {
    // Arrange
    const rapports = new RapportMemoire([MODELE, { ...MODELE, id: "modele-2", code: "AUTRE" }]);

    // Act
    await rapports.modifierModele("modele-1", SAISIE, 0);

    // Assert
    expect(rapports.modeles[0]).toMatchObject({ code: "ZETA", type: "CONSOMMATION", version: 1 });
    expect(rapports.modeles[1]?.version).toBe(0);
    expect(await refus(rapports.modifierModele("modele-1", SAISIE, 0))).toBe("409 commun.conflit.modification-concurrente");
    expect(await refus(rapports.modifierModele("inconnu", SAISIE, 0))).toBe("404 rapport.modele.introuvable");
  });

  it("exécute un modèle connu et signale un modèle modifié par autrui", async () => {
    // Arrange
    const rapports = new RapportMemoire([MODELE, { ...MODELE, id: "modele-2", type: "RESISTANCE" }]);
    rapports.modifierParAutrui("modele-1");

    // Act
    const tableau = await rapports.executerModele("modele-1");

    // Assert
    expect(tableau.type).toBe("INTERVENTIONS");
    expect((await rapports.executerModele("modele-2")).type).toBe("INTERVENTIONS");
    expect(rapports.modeles.map((modele) => modele.version)).toEqual([1, 0]);
    expect(await refus(rapports.executerModele("inconnu"))).toBe("404 rapport.modele.introuvable");
    expect((await rapports.listerTypes()).map((type) => type.type)).toEqual(["CONSOMMATION", "ALERTES", "INTERVENTIONS", "RESISTANCE",
      "CORRELATION"]);
  });
});
