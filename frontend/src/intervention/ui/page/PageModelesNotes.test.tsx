import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { NotesMemoire } from "../../../test/NotesMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ModeleNote } from "../../domaine/modele/Note";
import type { ApplicationVinaSign, CertificatEtablissement } from "../../domaine/modele/Signature";

const CHEMIN = "/administration/modeles-notes";
const CERTIFICAT: CertificatEtablissement = { sujet: "CN=CISSS de la Côte-Nord", emetteur: "CN=AC Santé Québec",
  valideDu: "2026-01-15T12:00:00Z", valideAu: "2027-01-15T12:00:00Z", empreinte: "0123456789abcdef0123456789abcdef" };
const APPLICATION: ApplicationVinaSign = { serveur: "https://vinasign.exemple", clientId: "vinamedic-cisss-cote-nord" };
const MODELE: ModeleNote = { id: "modele-1", code: "REVISION", libelles: { "fr-CA": "Révision", "en-CA": "Review" }, typeDocument: "NOTE-ATB",
  corps: "Intervention : {{type}}.", estActif: true, version: 0 };

function configuration(): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "intervention.lire", "intervention.modele.administrer"];
  return memoire;
}

function rendre(notes = new NotesMemoire([MODELE]), langue = "fr-CA") {
  return { notes, ...rendreRoute(CHEMIN, { notes, configuration: configuration(), langue }) };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function avecCertificat(): NotesMemoire {
  const notes = new NotesMemoire([MODELE]);
  notes.parametresSignature = { strategie: "PLATEFORME", certificat: CERTIFICAT, vinaSign: null };
  return notes;
}

function avecVinaSign(): NotesMemoire {
  const notes = new NotesMemoire([MODELE]);
  notes.parametresSignature = { strategie: "PLATEFORME", certificat: null, vinaSign: APPLICATION };
  return notes;
}

async function choisirSignature(notes: NotesMemoire, strategie: string) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(notes);
  await utilisateur.selectOptions(await screen.findByLabelText("Qui scelle les notes signées"), strategie);
  await utilisateur.click(screen.getByRole("button", { name: "Enregistrer la stratégie de signature" }));
  return rendu;
}

async function creer(corps: string) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(new NotesMemoire());
  await utilisateur.click(await screen.findByRole("button", { name: "Nouveau modèle" }));
  await utilisateur.type(within(modale()).getByLabelText("Code"), "SUIVI");
  await utilisateur.type(within(modale()).getByLabelText("Libellé (français)"), "Suivi");
  await utilisateur.selectOptions(await within(modale()).findByLabelText("Type de document"), "NOTE-ATB");
  await utilisateur.type(within(modale()).getByLabelText("Texte préétabli"), corps.replaceAll("{", "{{"));
  await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));
  return { utilisateur, ...rendu };
}

/** Chaque état de l'écran pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["création refusée", async () => { const rendu = await creer("Bonjour {{patient}}"); await within(modale()).findByRole("alert"); return rendu; }],
  ["modification", async () => {
    const utilisateur = userEvent.setup();
    const rendu = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le modèle REVISION" }));
    await within(modale()).findByLabelText("Type de document");
    return rendu;
  }],
  ["type de document retiré", async () => {
    const utilisateur = userEvent.setup();
    const rendu = rendre(new NotesMemoire([{ ...MODELE, typeDocument: "ANCIEN" }]));
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le modèle REVISION" }));
    await within(modale()).findByLabelText("Type de document");
    return rendu;
  }],
  ["signature avec certificat", async () => {
    const rendu = rendre(avecCertificat());
    await screen.findByText("CN=AC Santé Québec");
    return rendu;
  }],
  ["cachet refusé sans certificat", async () => {
    const rendu = await choisirSignature(new NotesMemoire([MODELE]), "ETABLISSEMENT");
    await screen.findByText(/Aucun certificat valide de l'établissement/);
    return rendu;
  }],
  ["signature avec application VinaSign", async () => {
    const rendu = rendre(avecVinaSign());
    await screen.findByText("vinamedic-cisss-cote-nord");
    return rendu;
  }],
  ["VinaSign refusé sans application", async () => {
    const rendu = await choisirSignature(new NotesMemoire([MODELE]), "VINASIGN");
    await screen.findByText(/la note ne peut pas être cachetée par VinaSign/);
    return rendu;
  }],
];

describe("modèles de note (VM-13, EF-14, EF-16)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const constat = await violations(container);

    // Assert
    expect(constat).toEqual([]);
  });

  it("liste les modèles dans la langue de la personne", async () => {
    // Act
    rendre(undefined, "en-CA");

    // Assert
    const ligne = (await screen.findByRole("cell", { name: "REVISION" })).closest("tr");
    expect(ligne).toHaveTextContent("Review");
    expect(ligne).toHaveTextContent("Active");
  });

  it("crée un modèle et le liste", async () => {
    // Act
    const { notes } = await creer("Intervention : {{type}}");

    // Assert
    expect(await screen.findByRole("cell", { name: "SUIVI" })).toBeInTheDocument();
    expect(notes.modeles[0]).toMatchObject({ code: "SUIVI", libelles: { "fr-CA": "Suivi" }, typeDocument: "NOTE-ATB", estActif: true });
  });

  it("nomme une variable inconnue sous le texte préétabli", async () => {
    // Act
    await creer("Bonjour {{patient}}");

    // Assert
    expect(await within(modale()).findAllByText(/variable inconnue/)).not.toHaveLength(0);
  });

  it("désactive un modèle sur sa version lue", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { notes } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le modèle REVISION" }));
    await within(modale()).findByLabelText("Type de document");
    await utilisateur.click(within(modale()).getByLabelText("Modèle actif"));

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByRole("cell", { name: "Désactivé" })).toBeInTheDocument();
    expect(notes.modeles[0]).toMatchObject({ code: "REVISION", estActif: false, version: 1, libelles: { "en-CA": "Review" },
      typeDocument: "NOTE-ATB" });
  });

  it("désigne le type d'identifiant imprimé comme NAM", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { notes } = rendre();
    await utilisateur.selectOptions(await screen.findByLabelText("Type d'identifiant imprimé comme NAM"), "type-nam");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le paramètre" }));

    // Assert
    expect(await screen.findByText("Paramètre enregistré.")).toBeInTheDocument();
    expect(notes.typeAssuranceMaladie).toBe("type-nam");
  });

  it("retire le NAM imprimé", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const notes = new NotesMemoire([MODELE]);
    notes.typeAssuranceMaladie = "type-nam";
    rendre(notes);
    await utilisateur.selectOptions(await screen.findByLabelText("Type d'identifiant imprimé comme NAM"), "");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Enregistrer le paramètre" }));

    // Assert
    expect(await screen.findByText("Paramètre enregistré.")).toBeInTheDocument();
    expect(notes.typeAssuranceMaladie).toBeNull();
  });

  it("annonce un serveur en panne", async () => {
    // Arrange
    const notes = new NotesMemoire();
    notes.estEnPanne = true;

    // Act
    rendre(notes);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });

  it("ouvre un modèle sans libellé en vide plutôt qu'absent", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new NotesMemoire([{ ...MODELE, libelles: {} }]));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le modèle REVISION" }));

    // Assert
    expect(within(modale()).getByLabelText("Libellé (français)")).toHaveValue("");
    expect(within(modale()).getByLabelText("Libellé (anglais)")).toHaveValue("");
  });

  it("propose les types de document en vigueur, libellés dans la langue de la personne (VM-13b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(undefined, "en-CA");

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "New template" }));

    // Assert
    const liste = await within(modale()).findByLabelText("Document type");
    expect(within(liste).getAllByRole("option").map((option) => option.textContent)).toEqual(["Choose a document type",
      "Stewardship note (NOTE-ATB)"]);
  });

  it("garde proposé et choisi le type retiré d'un modèle existant (VM-13b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    rendre(new NotesMemoire([{ ...MODELE, typeDocument: "ANCIEN" }]));

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le modèle REVISION" }));

    // Assert
    expect(await within(modale()).findByRole("option", { name: "Ancienne note (ANCIEN) — retiré du catalogue", selected: true }))
      .toBeInTheDocument();
  });

  it("invite à désigner le catalogue quand aucun type de document n'est proposé (VM-13b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const notes = new NotesMemoire();
    notes.typesDocuments = [];
    rendre(notes);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau modèle" }));

    // Assert
    expect(await within(modale()).findByText(/désignez le catalogue des types de document/)).toBeInTheDocument();
  });

  it("annonce des types de document indisponibles dans la modale (VM-13b)", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const notes = new NotesMemoire();
    notes.estTypesDocumentsEnPanne = true;
    rendre(notes);

    // Act
    await utilisateur.click(await screen.findByRole("button", { name: "Nouveau modèle" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
  });

  it("décrit le certificat de l'établissement déclaré, sans sa clé (VM-13d)", async () => {
    // Act
    rendre(avecCertificat(), "en-CA");

    // Assert
    expect(await screen.findByText("CN=CISSS de la Côte-Nord")).toBeInTheDocument();
    expect(screen.getByText("0123456789abcdef0123456789abcdef")).toBeInTheDocument();
    expect(screen.getByText(/^From .*2026 to .*2027$/)).toBeInTheDocument();
    expect(screen.getByLabelText("Who seals signed notes")).toHaveValue("PLATEFORME");
  });

  it("fait sceller les notes par le certificat de l'établissement (VM-13d)", async () => {
    // Arrange
    const notes = avecCertificat();

    // Act
    await choisirSignature(notes, "ETABLISSEMENT");

    // Assert
    expect(await screen.findByText("Stratégie de signature enregistrée.")).toBeInTheDocument();
    expect(notes.parametresSignature.strategie).toBe("ETABLISSEMENT");
  });

  it("dit qu'aucun certificat n'est déclaré et explique le refus du cachet de l'établissement (VM-13d)", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE]);

    // Act
    await choisirSignature(notes, "ETABLISSEMENT");

    // Assert
    expect(await screen.findByText(/Aucun certificat valide de l'établissement/)).toBeInTheDocument();
    expect(screen.getByText(/seule la plateforme peut sceller les notes/)).toBeInTheDocument();
    expect(notes.parametresSignature.strategie).toBe("PLATEFORME");
  });

  it("annonce une stratégie de signature illisible sans proposer de la choisir (VM-13d)", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE]);
    notes.estSignatureEnPanne = true;

    // Act
    rendre(notes);

    // Assert
    const section = (await screen.findByRole("heading", { name: "Signature des notes" })).closest("section");
    expect(await within(section ?? document.body).findByRole("alert")).toBeInTheDocument();
    expect(screen.queryByLabelText("Qui scelle les notes signées")).not.toBeInTheDocument();
  });

  it("décrit l'application VinaSign déclarée, sans sa clé, et la fait sceller les notes (VM-13e)", async () => {
    // Arrange
    const notes = avecVinaSign();

    // Act
    await choisirSignature(notes, "VINASIGN");

    // Assert
    expect(await screen.findByText("Stratégie de signature enregistrée.")).toBeInTheDocument();
    expect(screen.getByText("https://vinasign.exemple")).toBeInTheDocument();
    expect(notes.parametresSignature.strategie).toBe("VINASIGN");
  });

  it("dit qu'aucune application VinaSign n'est déclarée et explique le refus (VM-13e)", async () => {
    // Arrange
    const notes = new NotesMemoire([MODELE]);

    // Act
    await choisirSignature(notes, "VINASIGN");

    // Assert
    expect(await screen.findByText(/la note ne peut pas être cachetée par VinaSign/)).toBeInTheDocument();
    expect(screen.getByText(/demandez-la à l'éditeur pour faire cacheter vos notes par VinaSign/)).toBeInTheDocument();
    expect(notes.parametresSignature.strategie).toBe("PLATEFORME");
  });
});
