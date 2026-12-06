import { describe, expect, it } from "vitest";
import { CRITERES_PAR_DEFAUT } from "../suivi/domaine/regle/listesTravail";
import { AJOUTE, EN_ALERTE, ENCORE_LA, LISTE_UNITE, listesGarnies, SORTI } from "./donneesListesTravail";
import { ListesTravailMemoire } from "./ListesTravailMemoire";

const SANS_FILTRE = CRITERES_PAR_DEFAUT;
const AUTRE_MEDECIN = { ...ENCORE_LA, patientId: "eeeeeeee-0000-4000-8000-000000000005",
  sejour: { ...EN_ALERTE.sejour, id: "s-5", medecin: { code: "M-01", nom: "Dr Gagnon" } } as typeof EN_ALERTE.sejour };

describe("ListesTravailMemoire", () => {
  it("refuse comme l'API une liste ou une version inconnue, et un nom vide", async () => {
    // Arrange
    const memoire = new ListesTravailMemoire([LISTE_UNITE]);

    // Act
    const lecture = memoire.lireListe("l-9");

    // Assert
    await expect(lecture).rejects.toMatchObject({ statut: 404 });
    await expect(memoire.renommerListe("l-9", "X", 0)).rejects.toMatchObject({ statut: 409 });
    await expect(memoire.creerListe({ nom: " ", nature: "PERSONNELLE", uniteId: "", specialiteCode: "" }))
      .rejects.toMatchObject({ statut: 400 });
  });

  it("crée une liste de chaque nature avec sa seule référence", async () => {
    // Arrange
    const memoire = new ListesTravailMemoire();

    // Act
    const unite = await memoire.creerListe({ nom: "A", nature: "UNITE", uniteId: "u-1", specialiteCode: "MED" });

    // Assert
    expect(unite).toMatchObject({ uniteId: "u-1", specialiteCode: null });
    expect(await memoire.creerListe({ nom: "B", nature: "PERSONNELLE", uniteId: "u-1", specialiteCode: "MED" }))
      .toMatchObject({ uniteId: null, specialiteCode: null });
  });

  it("refuse une entrée en double ou une version dépassée, et ajoute un usager inconnu de la liste", async () => {
    // Arrange
    const memoire = listesGarnies();

    // Act
    const doublon = memoire.inscrireUsager("l-perso", AJOUTE.patientId, { annotation: "", estRetire: false });

    // Assert
    await expect(doublon).rejects.toMatchObject({ statut: 409 });
    await expect(memoire.modifierUsager("l-perso", AJOUTE.patientId, { annotation: "", estRetire: false }, 0))
      .rejects.toMatchObject({ statut: 409 });
    await expect(memoire.modifierUsager("l-vide", "p-9", { annotation: "", estRetire: false }, 0)).rejects.toMatchObject({ statut: 409 });
    await memoire.inscrireUsager("l-vide", "p-9", { annotation: " Note ", estRetire: false });
    expect((await memoire.consulterUsagers("l-vide", SANS_FILTRE, 1)).elements[0]).toMatchObject({ origine: "AJOUTE",
      entree: { annotation: "Note", version: 0 } });
    expect((await memoire.consulterUsagers("l-inconnue", SANS_FILTRE, 1)).total).toBe(0);
  });

  it("filtre comme l'API : « et » entre les filtres, « ou » dans un filtre, un usager sans séjour écarté par tout filtre", async () => {
    // Arrange
    const memoire = new ListesTravailMemoire([LISTE_UNITE], { "l-med": [EN_ALERTE, SORTI, AUTRE_MEDECIN] });

    // Act
    const page = await memoire.consulterUsagers("l-med", { ...SANS_FILTRE, medecins: ["M-12", "M-01"], motifs: ["PNEU"] }, 1);

    // Assert
    expect(page.elements.map((usager) => usager.patientId)).toEqual([EN_ALERTE.patientId, AUTRE_MEDECIN.patientId]);
    expect((await memoire.consulterUsagers("l-med", { ...SANS_FILTRE, specialites: ["CHI"] }, 1)).total).toBe(0);
  });

  it("propose les valeurs des filtres portées par les usagers de la liste, sans doublon et triées par code", async () => {
    // Arrange
    const memoire = new ListesTravailMemoire([LISTE_UNITE], { "l-med": [EN_ALERTE, SORTI, ENCORE_LA, AUTRE_MEDECIN] });

    // Act
    const valeurs = await memoire.lireValeursFiltres("l-med");

    // Assert
    expect(valeurs.medecins.map((medecin) => medecin.code)).toEqual(["M-01", "M-12"]);
    expect(valeurs.motifs.map((motif) => motif.code)).toEqual(["PNEU"]);
    expect(valeurs.specialites.map((specialite) => specialite.code)).toEqual(["MED"]);
    expect(await memoire.lireValeursFiltres("l-inconnue")).toEqual({ medecins: [], motifs: [], specialites: [] });
  });

  it("transfère un suivi existant et refuse un suivi absent ou déjà pris", async () => {
    // Arrange
    const memoire = listesGarnies();
    await memoire.prendreEnCharge(EN_ALERTE.patientId, "u-inconnu");

    // Act
    const deja = memoire.prendreEnCharge(EN_ALERTE.patientId, null);

    // Assert
    await expect(deja).rejects.toMatchObject({ statut: 409 });
    expect((await memoire.lireSuivi(EN_ALERTE.patientId)).responsable).toBe("u-inconnu");
    await expect(memoire.transferer("p-absent", "u-julie", 0)).rejects.toMatchObject({ statut: 409 });
  });
});
