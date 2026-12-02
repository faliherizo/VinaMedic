import { describe, expect, it } from "vitest";
import { ClientHttpFactice } from "../../../test/ClientHttpFactice";
import type { ModeleNoteDto, NoteDto } from "../dto/NoteDto";
import { NotesGatewayHttp } from "./NotesGatewayHttp";

const MODELE: ModeleNoteDto = { id: "m-1", code: "REVISION", libelles: { "fr-CA": "Révision" }, typeDocument: "NOTE-ATB", corps: "{{type}}",
  estActif: true, version: 2 };
const SIGNATURE = { version: 1, signataire: "sujet-1", signataireNom: "Pharm. Léa Roy", le: "2026-11-30T17:00:00Z", empreinte: "a".repeat(64) };
const NOTE: NoteDto = { id: "n-1", interventionId: "i-1", typeDocument: "NOTE-ATB", etat: "SIGNEE",
  versions: [{ no: 1, contenu: "Texte", par: "sujet-1", parNom: null, le: "2026-11-30T15:00:00Z" }], signatures: [SIGNATURE], version: 1 };
const SAISIE = { code: "REVISION", libelles: { "fr-CA": "Révision" }, typeDocument: "NOTE-ATB", corps: "{{type}}", estActif: true };

describe("NotesGatewayHttp (VM-13)", () => {
  it("lit les modèles du tenant", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/modeles-notes": () => [MODELE] });

    // Act
    const modeles = await new NotesGatewayHttp(http).listerModeles();

    // Assert
    expect(modeles).toEqual([MODELE]);
  });

  it("lit les types de document proposés (VM-13b)", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/types-documents": () => [{ code: "NOTE-ATB", libelles: { "fr-CA": "Note" },
      estEnVigueur: true }] });

    // Act
    const types = await new NotesGatewayHttp(http).listerTypesDocuments();

    // Assert
    expect(types).toEqual([{ code: "NOTE-ATB", libelles: { "fr-CA": "Note" }, estEnVigueur: true }]);
  });

  it("crée puis modifie un modèle sur sa version lue", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/modeles-notes": () => undefined,
      "PUT /api/v1/intervention/modeles-notes/m-1": () => undefined });
    const gateway = new NotesGatewayHttp(http);
    await gateway.creerModele(SAISIE);

    // Act
    await gateway.modifierModele("m-1", SAISIE, 2);

    // Assert
    expect(http.appels).toEqual([{ chemin: "/api/v1/intervention/modeles-notes", corps: SAISIE },
      { chemin: "PUT /api/v1/intervention/modeles-notes/m-1", corps: SAISIE, version: 2 }]);
  });

  it("lit et désigne le type imprimé comme NAM, et liste les types d'identifiant", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/parametres-notes": () => ({ typeAssuranceMaladie: "t-1" }),
      "PUT /api/v1/intervention/parametres-notes": () => undefined,
      "/api/v1/referentiels/types-identifiant": () => [{ id: "t-1", code: "NAM", libelles: { "fr-CA": "NAM" }, portee: "LOCATAIRE" }] });
    const gateway = new NotesGatewayHttp(http);

    // Act
    const type = await gateway.lireTypeAssuranceMaladie();

    // Assert
    expect(type).toBe("t-1");
    await gateway.designerTypeAssuranceMaladie(null);
    expect(http.appels.at(-1)).toEqual({ chemin: "PUT /api/v1/intervention/parametres-notes", corps: { typeAssuranceMaladie: null } });
    expect(await gateway.listerTypesIdentifiant()).toEqual([{ id: "t-1", code: "NAM", libelles: { "fr-CA": "NAM" } }]);
  });

  it("liste, génère et lit les notes d'une intervention, auteurs nommés quand l'annuaire les connaît", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/interventions/i-1/notes": () => [{ id: "n-1", modeleId: "m-1",
      typeDocument: "NOTE-ATB", etat: "BROUILLON", versionCourante: 1, modifieeLe: "2026-11-30T15:00:00Z", version: 0 }],
    "/api/v1/intervention/notes/n-1": () => NOTE });
    const gateway = new NotesGatewayHttp(http);

    // Act
    const note = await gateway.lireNote("n-1");

    // Assert
    expect(note.versions[0]?.par).toBe("sujet-1");
    expect(note.signatures[0]?.signataire).toBe("Pharm. Léa Roy");
    expect((await gateway.listerNotes("i-1"))[0]?.etat).toBe("BROUILLON");
    await gateway.generer("i-1", "m-1");
    expect(http.appels.at(-1)).toEqual({ chemin: "/api/v1/intervention/interventions/i-1/notes", corps: { modeleId: "m-1" } });
  });

  it("modifie et signe sur la version lue, vérifie et télécharge le PDF", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "PUT /api/v1/intervention/notes/n-1": () => undefined,
      "/api/v1/intervention/notes/n-1/signature": () => undefined,
      "/api/v1/intervention/notes/n-1/verification": () => ({ statut: "INTACTE", signature: { ...SIGNATURE, signataireNom: null } }),
      "/api/v1/intervention/notes/n-1/pdf": () => "%PDF" });
    const gateway = new NotesGatewayHttp(http);
    await gateway.modifier("n-1", "Texte revu", 1);

    // Act
    await gateway.signer("n-1", "secret", 2);

    // Assert
    expect(http.appels).toEqual([{ chemin: "PUT /api/v1/intervention/notes/n-1", corps: { contenu: "Texte revu" }, version: 1 },
      { chemin: "/api/v1/intervention/notes/n-1/signature", corps: { motDePasse: "secret" }, version: 2 }]);
    expect(await gateway.verifier("n-1")).toEqual({ statut: "INTACTE", signature: { version: 1, signataire: "sujet-1",
      le: "2026-11-30T17:00:00Z", empreinte: "a".repeat(64) } });
    expect((await gateway.telechargerPdf("n-1")).nom).toBe("pdf");
  });

  it("rend une vérification sans signature pour une note jamais signée", async () => {
    // Arrange
    const http = new ClientHttpFactice({ "/api/v1/intervention/notes/n-2/verification": () => ({ statut: "NON_SIGNEE", signature: null }) });

    // Act
    const verification = await new NotesGatewayHttp(http).verifier("n-2");

    // Assert
    expect(verification).toEqual({ statut: "NON_SIGNEE", signature: null });
  });
});
