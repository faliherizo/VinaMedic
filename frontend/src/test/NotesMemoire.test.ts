import { describe, expect, it } from "vitest";
import { ErreurApi } from "../commun/domaine/erreur/ErreursApi";
import type { ModeleNote, SaisieModeleNote } from "../intervention/domaine/modele/Note";
import { MOT_DE_PASSE, NotesMemoire } from "./NotesMemoire";

const MODELE: ModeleNote = { id: "modele-1", code: "REVISION", libelles: { "fr-CA": "Révision" }, typeDocument: "NOTE-ATB",
  corps: "Texte {{type}}", estActif: true, version: 0 };
const SAISIE: SaisieModeleNote = { code: "SUIVI", libelles: { "fr-CA": "Suivi" }, typeDocument: "NOTE-ATB", corps: "{{date}}", estActif: true };

async function refus(promesse: Promise<unknown>): Promise<string> {
  return promesse.then(() => "aucun refus", (erreur: unknown) => (erreur instanceof ErreurApi ? `${String(erreur.statut)} ${erreur.code}`
    : String(erreur)));
}

async function noteGeneree(): Promise<NotesMemoire> {
  const notes = new NotesMemoire([MODELE, { ...MODELE, id: "modele-2", code: "ANCIEN", estActif: false }]);
  await notes.generer("i-1", "modele-1");
  return notes;
}

describe("doublure des notes (VM-13) : règles observables de l'API", () => {
  it("refuse un code de modèle déjà pris, une variable inconnue et un libellé français vide", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE]);

    // Act
    const refus1 = await refus(notes.creerModele({ ...SAISIE, code: "REVISION" }));

    // Assert
    expect(refus1).toBe("409 intervention.modele.code-existant");
    expect(await refus(notes.creerModele({ ...SAISIE, corps: "{{patient}}" }))).toBe("400 commun.validation.invalide");
    expect(await refus(notes.creerModele({ ...SAISIE, libelles: {} }))).toBe("400 commun.validation.invalide");
    expect(await refus(notes.creerModele(SAISIE))).toBe("aucun refus");
  });

  it("modifie un modèle sur sa version lue seulement", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE]);

    // Act
    const inconnu = await refus(notes.modifierModele("absent", SAISIE, 0));

    // Assert
    expect(inconnu).toBe("404 intervention.modele.introuvable");
    expect(await refus(notes.modifierModele("modele-1", SAISIE, 5))).toBe("409 commun.conflit.modification-concurrente");
    expect(await refus(notes.modifierModele("modele-1", { ...SAISIE, corps: "{{x}}" }, 0))).toBe("400 commun.validation.invalide");
    await notes.modifierModele("modele-1", SAISIE, 0);
    expect(notes.modeles[0]).toMatchObject({ code: "REVISION", corps: "{{date}}", version: 1 });
  });

  it("refuse de générer d'un modèle inconnu ou désactivé", async () => {
    // Arrange
    const notes = await noteGeneree();

    // Act
    const inconnu = await refus(notes.generer("i-1", "absent"));

    // Assert
    expect(inconnu).toBe("400 commun.validation.invalide");
    expect(await refus(notes.generer("i-1", "modele-2"))).toBe("422 intervention.modele.inactif");
    expect(await notes.listerNotes("i-1")).toHaveLength(1);
    expect(await notes.listerNotes("autre")).toHaveLength(0);
  });

  it("modifie et signe une note sur sa version lue", async () => {
    // Arrange
    const notes = await noteGeneree();

    // Act
    const vide = await refus(notes.modifier("note-1", " ", 0));

    // Assert
    expect(vide).toBe("400 commun.validation.invalide");
    expect(await refus(notes.modifier("absente", "x", 0))).toBe("404 intervention.note.introuvable");
    expect(await refus(notes.modifier("note-1", "x", 3))).toBe("409 commun.conflit.modification-concurrente");
    expect(await refus(notes.signer("absente", MOT_DE_PASSE, 0))).toBe("404 intervention.note.introuvable");
    expect(await refus(notes.signer("note-1", MOT_DE_PASSE, 3))).toBe("409 commun.conflit.modification-concurrente");
    expect(await refus(notes.signer("note-1", "faux", 0))).toBe("403 intervention.note.signature-refusee");
    await notes.signer("note-1", MOT_DE_PASSE, 0);
    await notes.modifier("note-1", "Revu", 1);
    expect(await notes.lireNote("note-1")).toMatchObject({ etat: "BROUILLON", version: 2 });
    expect(await refus(notes.lireNote("absente"))).toBe("404 intervention.note.introuvable");
  });

  it("vérifie, télécharge et simule les pannes", async () => {
    // Arrange
    const notes = await noteGeneree();

    // Act
    const nonSignee = await notes.verifier("note-1");

    // Assert
    expect(nonSignee).toEqual({ statut: "NON_SIGNEE", signature: null });
    await notes.signer("note-1", MOT_DE_PASSE, 0);
    expect((await notes.verifier("note-1")).statut).toBe("INTACTE");
    notes.estAlteree = true;
    expect((await notes.verifier("note-1")).statut).toBe("ALTEREE");
    expect((await notes.verifier("absente")).statut).toBe("NON_SIGNEE");
    expect((await notes.telechargerPdf("note-1")).nom).toBe("note-note-1.pdf");
    notes.estVerificationEnPanne = true;
    notes.estPdfEnPanne = true;
    notes.estEnPanne = true;
    expect(await refus(notes.verifier("note-1"))).toBe("500 commun.erreur-interne");
    expect(await refus(notes.telechargerPdf("note-1"))).toBe("500 commun.erreur-interne");
    expect(await refus(notes.listerModeles())).toBe("500 commun.erreur-interne");
    expect(await refus(notes.listerNotes("i-1"))).toBe("500 commun.erreur-interne");
  });

  it("désigne le type imprimé comme NAM et simule une écriture d'autrui", async () => {
    // Arrange
    const notes = await noteGeneree();

    // Act
    await notes.designerTypeAssuranceMaladie("type-nam");

    // Assert
    expect(await notes.lireTypeAssuranceMaladie()).toBe("type-nam");
    expect(await notes.listerTypesIdentifiant()).toHaveLength(1);
    notes.modifierParAutrui("note-1");
    notes.modifierParAutrui("autre");
    expect((await notes.lireNote("note-1")).version).toBe(1);
  });
});
