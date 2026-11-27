import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import { PharmacieMemoire } from "./PharmacieMemoire";

const DESCRIPTION = { libelleFrancais: "Vancomycine", libelleAnglais: "", abreviation: "VAN", codeAtc: "J01XA01" };

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas (ADR 0040). */
describe("PharmacieMemoire", () => {
  it("tient pour introuvable un antimicrobien inconnu à la relecture", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();

    // Act & Assert
    await expect(pharmacie.lireAntimicrobien("a-inconnu")).rejects.toEqual(new ErreurApi(404, "pharmacie.antimicrobien.introuvable"));
  });

  it("refuse une version dépassée sans autre session connue en nommant une autre personne", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    const id = await pharmacie.creerAntimicrobien({ ...DESCRIPTION, code: "VANCO" });

    // Act & Assert
    await expect(pharmacie.modifierAntimicrobien(id, DESCRIPTION, 7)).rejects.toMatchObject({
      statut: 409, conflit: { auteur: "Une autre personne" },
    });
  });
});
