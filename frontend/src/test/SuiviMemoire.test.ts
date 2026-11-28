import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { FENETRE_PAR_DEFAUT, FENETRE_PRECEDENTE, SuiviMemoire } from "./SuiviMemoire";

const CONTENU = { sejours: [], antibiotiques: [], cultures: [], analyses: [{ analyse: { id: "a-1", code: "CRP", abreviation: null,
  libelles: {} }, mesures: [] }] };

describe("SuiviMemoire", () => {
  it("rend la ligne du temps de l'usager sur la fenêtre par défaut", async () => {
    // Arrange
    const suivi = new SuiviMemoire({ "p-1": CONTENU });

    // Act
    const ligne = await suivi.consulterLigneTemps("p-1", null);

    // Assert
    expect(ligne).toEqual({ patientId: "p-1", ...FENETRE_PAR_DEFAUT, ...CONTENU });
  });

  it("rend une autre fenêtre vide, et une ligne vide pour un usager sans données", async () => {
    // Arrange
    const suivi = new SuiviMemoire({ "p-1": CONTENU });

    // Act
    const precedente = await suivi.consulterLigneTemps("p-1", FENETRE_PRECEDENTE);

    // Assert
    expect(precedente.analyses).toEqual([]);
    expect([precedente.du, precedente.au]).toEqual([FENETRE_PRECEDENTE.du, FENETRE_PRECEDENTE.au]);
    expect((await suivi.consulterLigneTemps("p-2", null)).analyses).toEqual([]);
  });

  it("refuse comme l'API un usager inconnu (404) et une fenêtre inversée (400 nommant au)", async () => {
    // Arrange
    const suivi = new SuiviMemoire();
    suivi.patientsInconnus.add("p-9");

    // Act
    const refus = suivi.consulterLigneTemps("p-9", null);

    // Assert
    await expect(refus).rejects.toEqual(new ErreurApi(404, "suivi.patient-introuvable"));
    await expect(suivi.consulterLigneTemps("p-1", { du: "2026-11-14", au: "2026-11-01" })).rejects.toMatchObject({ statut: 400,
      erreurs: [{ champ: "au" }] });
  });
});
