import { describe, expect, it } from "vitest";
import type { AlerteATraiter } from "../intervention/domaine/modele/Intervention";
import { AUCUN_FILTRE } from "../intervention/domaine/regle/interventions";
import { InterventionMemoire } from "./InterventionMemoire";

const NOUVELLE = { patientId: "p-1", alerte: null, type: "ARRET", recommandation: "Cesser", resultat: "" };
const ALERTE: AlerteATraiter = { id: "a-1", patientId: "p-1", regle: { code: "R1", libelles: { "fr-CA": "Règle" } },
  motif: { code: "decision.motif.duree", arguments: {} }, version: 0 };

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas ; un comportement par essai. */
describe("InterventionMemoire", () => {
  it("tient pour introuvable une intervention inconnue à la lecture", async () => {
    // Arrange
    const memoire = new InterventionMemoire();

    // Act & Assert
    await expect(memoire.lireIntervention("i-9")).rejects.toMatchObject({ statut: 404 });
  });

  it("tient pour introuvable une intervention inconnue au suivi", async () => {
    // Arrange
    const memoire = new InterventionMemoire();

    // Act & Assert
    await expect(memoire.suivre("i-9", { date: "2026-11-28", commentaire: "x", resultat: "" }, 0)).rejects.toMatchObject({ statut: 404 });
  });

  it("refuse une recommandation vide", async () => {
    // Arrange
    const memoire = new InterventionMemoire();

    // Act & Assert
    await expect(memoire.consigner({ ...NOUVELLE, recommandation: " " })).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "recommandation", code: "intervention.recommandation.invalide" }] });
  });

  it("refuse une date de suivi future", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    const id = await memoire.consigner(NOUVELLE);

    // Act & Assert
    await expect(memoire.suivre(id, { date: "2099-01-01", commentaire: "x", resultat: "" }, 0)).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "date", code: "intervention.suivi.date-invalide" }] });
  });

  it("refuse un motif de correction vide", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    const id = await memoire.consigner(NOUVELLE);

    // Act & Assert
    await expect(memoire.corriger(id, { motif: "", type: "DESESCALADE", resultat: "", recommandation: "" }, 0)).rejects.toMatchObject({ statut: 400, erreurs: [{ champ: "motif", code: "intervention.motif.invalide" }] });
  });

  it("refuse une consignation sur une alerte inconnue", async () => {
    // Arrange
    const memoire = new InterventionMemoire();

    // Act & Assert
    await expect(memoire.consigner({ ...NOUVELLE, alerte: { id: "a-9", version: 0 } }))
      .rejects.toMatchObject({ statut: 404, code: "decision.alerte.introuvable" });
  });

  it("refuse de répondre à une alerte sans la permission de la traiter", async () => {
    // Arrange
    const memoire = new InterventionMemoire([], [ALERTE]);
    memoire.peutTraiterLesAlertes = false;

    // Act & Assert
    await expect(memoire.consigner({ ...NOUVELLE, alerte: { id: "a-1", version: 0 } }))
      .rejects.toMatchObject({ statut: 403, code: "decision.alerte.traitement-interdit" });
  });

  it("corrige le type seul et avance la version", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    const id = await memoire.consigner(NOUVELLE);

    // Act
    await memoire.corriger(id, { motif: "Erreur", type: "DESESCALADE", resultat: "", recommandation: "" }, 0);

    // Assert
    expect(await memoire.lireIntervention(id)).toMatchObject({ type: { code: "DESESCALADE" }, recommandation: "Cesser", version: 1 });
  });

  it("annonce une panne à la lecture de la liste", async () => {
    // Arrange
    const memoire = new InterventionMemoire();
    memoire.estEnPanne = true;

    // Act & Assert
    await expect(memoire.listerInterventions(AUCUN_FILTRE, 1)).rejects.toMatchObject({ statut: 500 });
  });
});
