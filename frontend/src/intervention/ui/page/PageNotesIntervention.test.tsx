import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { MOT_DE_PASSE, NotesMemoire } from "../../../test/NotesMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ModeleNote, Note } from "../../domaine/modele/Note";

const CHEMIN = "/antibiogouvernance/interventions/i-1/notes";
const MODELE: ModeleNote = { id: "modele-1", code: "REVISION", libelles: { "fr-CA": "Révision de l'antibiothérapie" }, typeDocument: "NOTE-ATB",
  corps: "Intervention : {{type}}. Réévaluer à 72 h.", estActif: true, version: 0 };
const INACTIF: ModeleNote = { ...MODELE, id: "modele-2", code: "ANCIEN", libelles: { "fr-CA": "Ancien modèle" }, estActif: false };
const NOTE: Note = { id: "note-1", interventionId: "i-1", typeDocument: "NOTE-ATB", etat: "BROUILLON",
  versions: [{ no: 1, contenu: "Texte initial de la note", par: "Pharm. Léa Roy", le: "2026-11-30T15:00:00Z" }], signatures: [], version: 0 };
const OUVRIR = "Ouvrir la note NOTE-ATB, version 1";
const TOUS_DROITS = ["intervention.lire", "intervention.note.rediger", "intervention.note.signer", "intervention.note.imprimer"];

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, ...permissions];
  return memoire;
}

function rendre(options: { readonly notes?: NotesMemoire; readonly permissions?: readonly string[] } = {}) {
  const notes = options.notes ?? new NotesMemoire([MODELE, INACTIF], [NOTE]);
  return { notes, ...rendreRoute(CHEMIN, { notes, configuration: configuration(options.permissions ?? TOUS_DROITS) }) };
}

async function ouvrirLaNote(options: Parameters<typeof rendre>[0] = {}) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(options);
  await utilisateur.click(await screen.findByRole("button", { name: OUVRIR }));
  await within(screen.getByRole("dialog")).findByText("Brouillon (non signée)");
  return { utilisateur, ...rendu };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function signer(motDePasse: string, options: Parameters<typeof rendre>[0] = {}) {
  const rendu = await ouvrirLaNote(options);
  await rendu.utilisateur.type(within(modale()).getByLabelText("Votre mot de passe"), motDePasse);
  await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Signer la version 1" }));
  return rendu;
}

function enPanne(): NotesMemoire {
  const notes = new NotesMemoire();
  notes.estEnPanne = true;
  return notes;
}

/** Chaque état de l'écran, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["liste vide", async () => { const rendu = rendre({ notes: new NotesMemoire([MODELE]) }); await screen.findByText("Aucune note pour cette intervention."); return rendu; }],
  ["lecture en échec", async () => { const rendu = rendre({ notes: enPanne() }); await screen.findByRole("alert"); return rendu; }],
  ["génération", async () => {
    const utilisateur = userEvent.setup();
    const rendu = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Générer une note" }));
    await within(modale()).findByRole("option", { name: "Révision de l'antibiothérapie" });
    return rendu;
  }],
  ["note ouverte", () => ouvrirLaNote()],
  ["signature refusée", async () => { const rendu = await signer("faux"); await within(modale()).findByRole("alert"); return rendu; }],
  ["note altérée", async () => {
    const notes = new NotesMemoire([MODELE], [{ ...NOTE, etat: "SIGNEE", signatures: [{ version: 1, signataire: "Pharm. Léa Roy",
      le: "2026-11-30T17:00:00Z", empreinte: "a".repeat(64) }] }]);
    notes.estAlteree = true;
    const utilisateur = userEvent.setup();
    const rendu = rendre({ notes });
    await utilisateur.click(await screen.findByRole("button", { name: OUVRIR }));
    await within(modale()).findByText(/^Altérée/);
    return rendu;
  }],
  ["lecture seule", () => ouvrirLaNote({ permissions: ["intervention.lire"] })],
];

describe("notes évolutives d'une intervention (VM-13, EF-14 à EF-16)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const constat = await violations(container);

    // Assert
    expect(constat).toEqual([]);
  });

  it("génère une note du modèle actif ; le modèle désactivé n'est pas proposé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { notes } = rendre({ notes: new NotesMemoire([MODELE, INACTIF]) });
    await utilisateur.click(await screen.findByRole("button", { name: "Générer une note" }));
    await within(modale()).findByRole("option", { name: "Révision de l'antibiothérapie" });
    await utilisateur.selectOptions(within(modale()).getByLabelText("Modèle de note"), "modele-1");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Générer" }));

    // Assert
    expect(await screen.findByRole("button", { name: OUVRIR })).toBeInTheDocument();
    expect(screen.queryByRole("option", { name: "Ancien modèle" })).toBeNull();
    expect(notes.notes[0]?.versions[0]?.contenu).toBe("Intervention : . Réévaluer à 72 h.");
  });

  it("nomme le champ quand aucun modèle n'est choisi", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Générer une note" }));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Générer" }));

    // Assert
    expect(await within(modale()).findByText("Choisissez un modèle de note de votre organisme.")).toBeInTheDocument();
  });

  it("enregistre une nouvelle version du texte sur la version lue", async () => {
    // Arrange
    const { utilisateur, notes } = await ouvrirLaNote();
    const texte = within(modale()).getByLabelText("Texte de la note (version 1)");
    await utilisateur.clear(texte);
    await utilisateur.type(texte, "Texte revu");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer une nouvelle version" }));

    // Assert
    expect(await within(modale()).findByLabelText("Texte de la note (version 2)")).toHaveValue("Texte revu");
    expect(notes.notes[0]?.versions).toHaveLength(2);
  });

  it("annonce une version dépassée sans enregistrer", async () => {
    // Arrange
    const { utilisateur, notes } = await ouvrirLaNote();
    notes.modifierParAutrui("note-1");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer une nouvelle version" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
    expect(notes.notes[0]?.versions).toHaveLength(1);
  });

  it("signe après la ressaisie du mot de passe et affiche une vérification intègre", async () => {
    // Act
    await signer(MOT_DE_PASSE);

    // Assert
    expect(await within(modale()).findByText("Signée")).toBeInTheDocument();
    expect(await within(modale()).findByText(/^Intègre : signée par Pharm. Léa Roy/)).toBeInTheDocument();
    expect(within(modale()).getByRole("list", { name: "Signatures de la note" })).toHaveTextContent("version 1");
    expect(within(modale()).queryByLabelText("Votre mot de passe")).toBeNull();
  });

  it("refuse un mot de passe faux et vide le champ", async () => {
    // Act
    await signer("faux");

    // Assert
    expect(await within(modale()).findByText("Mot de passe refusé : la note n'est pas signée.")).toBeInTheDocument();
    expect(within(modale()).getByLabelText("Votre mot de passe")).toHaveValue("");
    expect(within(modale()).getByText("Jamais signée.")).toBeInTheDocument();
  });

  it("télécharge le PDF de la note", async () => {
    // Arrange
    const { utilisateur, notes } = await ouvrirLaNote();

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Télécharger le PDF" }));

    // Assert
    expect(notes.telechargements).toEqual(["note-1"]);
  });

  it("n'offre ni rédaction, ni signature, ni PDF sans les permissions", async () => {
    // Act
    await ouvrirLaNote({ permissions: ["intervention.lire"] });

    // Assert
    expect(within(modale()).getByText("Texte initial de la note")).toBeInTheDocument();
    expect(within(modale()).queryByRole("button", { name: "Enregistrer une nouvelle version" })).toBeNull();
    expect(within(modale()).queryByRole("button", { name: "Télécharger le PDF" })).toBeNull();
    expect(screen.queryByRole("button", { name: "Générer une note" })).toBeNull();
  });

  it("annonce le nombre de notes et ramène aux interventions", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByText("1 note.")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Retour aux interventions" })).toHaveAttribute("href", "/antibiogouvernance/interventions");
  });

  it("annonce les modèles indisponibles dans la génération et se referme", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const notes = new NotesMemoire([MODELE], [NOTE]);
    notes.estEnPanne = true;
    rendre({ notes });
    await utilisateur.click(await screen.findByRole("button", { name: "Générer une note" }));
    await within(modale()).findByRole("alert");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("annonce une vérification indisponible et un PDF refusé, puis se referme", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE], [NOTE]);
    notes.estVerificationEnPanne = true;
    notes.estPdfEnPanne = true;
    const { utilisateur } = await ouvrirLaNote({ notes });
    await utilisateur.click(within(modale()).getByRole("button", { name: "Télécharger le PDF" }));
    expect(await within(modale()).findAllByRole("alert")).toHaveLength(2);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Fermer" }));

    // Assert
    expect(screen.queryByRole("dialog")).toBeNull();
  });

  it("dit en toutes lettres le dépôt de chaque version au dossier de l'usager (VM-13c)", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE, INACTIF], [NOTE]);
    notes.depots = [{ id: "d-1", noteId: "note-1", version: 1, versionRemplacee: null, strategie: "HL7_MDM", statut: "ECHEC", tentatives: 5,
      motif: "delai-depasse", creeLe: "2026-12-02T15:00:00Z", traiteLe: "2026-12-02T15:05:00Z" }];

    // Act
    await ouvrirLaNote({ notes });

    // Assert
    expect(await within(modale()).findByRole("list", { name: "Dépôts au dossier de l'usager" }))
      .toHaveTextContent("Version 1 : dépôt en échec — Délai d'accusé dépassé.");
  });

  it("annonce des dépôts illisibles sans fermer la note (VM-13c)", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE, INACTIF], [NOTE]);
    notes.estDepotsEnPanne = true;

    // Act
    await ouvrirLaNote({ notes });

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });
});
