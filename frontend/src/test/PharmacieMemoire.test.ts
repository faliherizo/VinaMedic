import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { AdministrationPatient } from "../pharmacie/domaine/modele/Administration";
import type { Antimicrobien } from "../pharmacie/domaine/modele/Antimicrobien";
import { PharmacieMemoire } from "./PharmacieMemoire";

const DESCRIPTION = { libelleFrancais: "Vancomycine", libelleAnglais: "", abreviation: "VAN", codeAtc: "J01XA01" };
const ADMINISTRATION: AdministrationPatient = {
  id: "ad-1", antimicrobienCode: "VANCO", abreviation: "VAN", libelles: { "fr-CA": "Vancomycine" }, quantite: 1, unite: "G", voie: "IV",
  administreeLe: "2026-11-27T08:00:00", jour: "2026-11-27", frequence: null, etat: "EN_VIGUEUR",
};

const DDD = { voie: "IV", quantite: 14, unite: "G", effetDu: "2019-01-01" };
const PIP: Antimicrobien = {
  id: "a-pip", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, abreviation: "P/T", codeAtc: "J01CR05",
  classeAtc: "J01CR", estSousSurveillance: true, dddEnVigueur: [DDD], historiqueDdd: [DDD],
  surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01", fin: "2027-01-01" }], version: 2,
};
const MOTIF = "Saisie erronée de la pharmacienne";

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
  it("refuse une reprise au motif trop court sur son champ (VM-01-R)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP]);

    // Act & Assert
    await expect(pharmacie.reprendre("a-pip", { proposee: { nature: "ANNULATION_DDD", ddd: DDD }, motif: "court", quantite: "",
      unite: "" }, 2)).rejects.toEqual(new ErreurApi(400, "commun.validation.invalide", [{ champ: "motif",
      code: "pharmacie.reprise.motif-invalide" }]));
  });

  it("refuse une reprise sur une version dépassée (VM-01-R)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP]);

    // Act & Assert
    await expect(pharmacie.reprendre("a-pip", { proposee: { nature: "ANNULATION_DDD", ddd: DDD }, motif: MOTIF, quantite: "",
      unite: "" }, 1)).rejects.toMatchObject({ statut: 409 });
  });

  it("corrige une DDD illisible à zéro, comme une saisie que le serveur refuserait (VM-01-R)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP]);

    // Act
    await pharmacie.reprendre("a-pip", { proposee: { nature: "CORRECTION_DDD", ddd: DDD }, motif: MOTIF, quantite: "x",
      unite: "G" }, 2);

    // Assert
    expect(pharmacie.antimicrobiens[0]?.historiqueDdd).toEqual([{ ...DDD, quantite: 0 }]);
    expect(pharmacie.antimicrobiens[0]?.version).toBe(3);
  });

  it("rouvre la dernière période et inscrit l'annulation du retrait au journal (VM-01-R)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP]);

    // Act
    await pharmacie.reprendre("a-pip", { proposee: { nature: "ANNULATION_RETRAIT", fin: "2027-01-01" }, motif: MOTIF, quantite: "",
      unite: "" }, 2);

    // Assert
    expect(pharmacie.antimicrobiens[0]?.surveillances).toEqual([{ debut: "2024-01-01", fin: "2025-01-01" },
      { debut: "2026-01-01", fin: null }]);
    expect((await pharmacie.listerReprises("a-pip", 1)).elements[0]).toEqual(expect.objectContaining({ nature: "ANNULATION_RETRAIT",
      voie: null, finAvant: "2027-01-01", avant: null }));
  });

  it("rend un journal vide pour un antimicrobien sans reprise (VM-01-R)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP]);

    // Act
    const page = await pharmacie.listerReprises("a-pip", 1);

    // Assert
    expect(page.elements).toEqual([]);
  });
});
