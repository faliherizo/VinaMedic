import { describe, expect, it } from "vitest";
import type { ContenuSaisi } from "../decision/domaine/modele/Decision";
import { AUCUN_FILTRE } from "../decision/domaine/regle/alertes";
import { DecisionMemoire } from "./DecisionMemoire";

const CONTENU: ContenuSaisi = { strategie: "DUREE_DEPASSEE", parametres: { dureeMaxJours: "7" }, priorite: "URGENTE",
  effetDu: "2026-12-01", suggestionFrancais: "Réévaluer", suggestionAnglais: "", delaiRearmementJours: "7", estActive: true };

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas. */
describe("DecisionMemoire", () => {
  it("tient pour introuvable une alerte inconnue, à la lecture comme à l'action", async () => {
    // Arrange
    const decision = new DecisionMemoire();

    // Act & Assert
    await expect(Promise.all([decision.lireAlerte("a-9"), decision.marquerVue("a-9", 0)])).rejects.toMatchObject({ statut: 404 });
  });

  it("tient pour introuvable une règle inconnue, à la lecture comme à la décision", async () => {
    // Arrange
    const decision = new DecisionMemoire();

    // Act & Assert
    await expect(Promise.all([decision.lireRegle("r-9"), decision.approuverVersion("r-9", 1, 0)])).rejects.toMatchObject({ statut: 404 });
  });

  it("refuse un code de règle mal formé, un seuil hors bornes à la rédaction et un refus sans motif", async () => {
    // Arrange
    const decision = new DecisionMemoire();
    const id = await decision.creerRegle({ code: "DUREE", libelleFrancais: "Durée", libelleAnglais: "", contenu: CONTENU });

    // Act
    const refus = await Promise.allSettled([
      decision.creerRegle({ code: "x", libelleFrancais: "Durée", libelleAnglais: "", contenu: CONTENU }),
      decision.redigerVersion(id, { ...CONTENU, parametres: { dureeMaxJours: "120" } }, 0),
      decision.refuserVersion(id, 1, " ", 0)]);

    // Assert
    expect(refus.map((issue) => issue.status)).toEqual(["rejected", "rejected", "rejected"]);
    expect((await decision.listerRegles(1)).total).toBe(1);
  });

  it("refuse une version de règle dépassée en nommant l'auteur", async () => {
    // Arrange
    const decision = new DecisionMemoire();
    const id = await decision.creerRegle({ code: "DUREE", libelleFrancais: "Durée", libelleAnglais: "", contenu: CONTENU });

    // Act & Assert
    await expect(decision.redigerVersion(id, CONTENU, 9)).rejects.toMatchObject({ statut: 409, conflit: { auteur: "Pharm. Bruno Gagnon" } });
  });

  it("liste toutes les alertes sans filtre", async () => {
    // Arrange
    const decision = new DecisionMemoire();

    // Act
    const page = await decision.listerAlertes(AUCUN_FILTRE, 1);

    // Assert
    expect(page).toEqual({ elements: [], page: 1, totalPages: 1, total: 0 });
  });
});
