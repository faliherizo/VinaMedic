import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { AdministrationPatient } from "../pharmacie/domaine/modele/Administration";
import { PharmacieMemoire } from "./PharmacieMemoire";

const DESCRIPTION = { libelleFrancais: "Vancomycine", libelleAnglais: "", abreviation: "VAN", codeAtc: "J01XA01" };
const ADMINISTRATION: AdministrationPatient = {
  id: "ad-1", antimicrobienCode: "VANCO", abreviation: "VAN", libelles: { "fr-CA": "Vancomycine" }, quantite: 1, unite: "G", voie: "IV",
  administreeLe: "2026-11-27T08:00:00", jour: "2026-11-27", frequence: null, etat: "EN_VIGUEUR",
};

/** La doublure répond comme l'API aux cas que les écrans n'atteignent pas (ADR 0040). */
describe("PharmacieMemoire", () => {
  it("tient pour introuvable un antimicrobien inconnu à la relecture", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();

    // Act & Assert
    await expect(pharmacie.lireAntimicrobien("a-inconnu")).rejects.toEqual(new ErreurApi(404, "pharmacie.antimicrobien.introuvable"));
  });

  it("tient pour introuvable un catalogue des médicaments inconnu du tenant (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();

    // Act & Assert
    await expect(pharmacie.designerCatalogueMedicaments("k-autre")).rejects.toEqual(new ErreurApi(404, "referentiel.catalogue.introuvable"));
  });

  it("désigne le catalogue des médicaments sans avancer la version des paramètres (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();

    // Act
    await pharmacie.designerCatalogueMedicaments("k-medicaments");

    // Assert
    expect(pharmacie.parametres).toEqual(expect.objectContaining({ catalogueMedicamentsId: "k-medicaments", version: 0 }));
  });

  it("tient pour introuvable un usager sans administrations connues, comme un usager d'un autre tenant (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();

    // Act & Assert
    await expect(pharmacie.listerAdministrations("p-autre", 1)).rejects.toEqual(new ErreurApi(404, "pharmacie.patient.introuvable"));
  });

  it("trie les administrations du même instant par identifiant décroissant (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    pharmacie.administrations = { "p-1": [ADMINISTRATION, { ...ADMINISTRATION, id: "ad-2" }] };

    // Act
    const page = await pharmacie.listerAdministrations("p-1", 1);

    // Assert
    expect(page.elements.map((administration) => administration.id)).toEqual(["ad-2", "ad-1"]);
    expect(page.totalPages).toBe(1);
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
