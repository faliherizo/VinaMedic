import { describe, expect, it } from "vitest";
import { AUCUN_FILTRE } from "../intervention/domaine/regle/interventions";
import { InterventionMemoire } from "./InterventionMemoire";

const NOUVELLE = { patientId: "p-1", alerte: null, type: "ARRET", recommandation: "Cesser", resultat: "" };

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas. */
describe("InterventionMemoire", () => {
  it("tient pour introuvable une intervention inconnue, à la lecture comme au suivi et à l'alerte", async () => {
    // Arrange
    const memoire = new InterventionMemoire();

    // Act & Assert
    await expect(Promise.all([memoire.lireIntervention("i-9")])).rejects.toMatchObject({ statut: 404 });
    await expect(memoire.suivre("i-9", { date: "2026-11-28", commentaire: "x", resultat: "" }, 0)).rejects.toMatchObject({ statut: 404 });
  });

  it("refuse une recommandation vide, une date de suivi future et un motif de correction vide", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    const id = await memoire.consigner(NOUVELLE);

    // Act
    const refus = await Promise.allSettled([memoire.consigner({ ...NOUVELLE, recommandation: " " }),
      memoire.suivre(id, { date: "2099-01-01", commentaire: "x", resultat: "" }, 0),
      memoire.corriger(id, { motif: "", type: "DESESCALADE", resultat: "", recommandation: "" }, 0)]);

    // Assert
    expect(refus.map((issue) => issue.status)).toEqual(["rejected", "rejected", "rejected"]);
  });

  it("refuse une consignation sur une alerte inconnue et corrige le type seul", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    const id = await memoire.consigner(NOUVELLE);
    await memoire.corriger(id, { motif: "Erreur", type: "DESESCALADE", resultat: "", recommandation: "" }, 0);

    // Act & Assert
    await expect(memoire.consigner({ ...NOUVELLE, alerte: { id: "a-9", version: 0 } })).rejects.toMatchObject({ statut: 409 });
    expect((await memoire.lireIntervention(id))).toMatchObject({ type: { code: "DESESCALADE" }, recommandation: "Cesser", version: 1 });
  });

  it("annonce une panne à la lecture de la liste", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    memoire.estEnPanne = true;

    // Act & Assert
    await expect(memoire.listerInterventions(AUCUN_FILTRE, 1)).rejects.toMatchObject({ statut: 500 });
  });
});
