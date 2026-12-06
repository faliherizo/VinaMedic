import { describe, expect, it } from "vitest";
import { AJOUTE, EN_ALERTE, LISTE_UNITE, listesGarnies } from "./donneesListesTravail";
import { ListesTravailMemoire } from "./ListesTravailMemoire";

const SANS_FILTRE = { tri: "PRIORITE" as const, ordre: "asc" as const, enAlerte: false, motif: "" };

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
