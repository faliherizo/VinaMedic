import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PARAMETRES_DESIGNES, PharmacieMemoire } from "../../../test/PharmacieMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";

const CHEMIN = "/administration/antimicrobiens";
const PIP_TAZO: Antimicrobien = {
  id: "a-pip", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" },
  abreviation: "P/T", codeAtc: "J01CR05", classeAtc: "J01CR", estSousSurveillance: true,
  dddEnVigueur: [{ voie: "IV", quantite: 14, unite: "G", effetDu: "2019-01-01" }],
  historiqueDdd: [{ voie: "IV", quantite: 14, unite: "G", effetDu: "2019-01-01" }],
  surveillances: [{ debut: "2024-01-01", fin: "2025-01-01" }, { debut: "2026-01-01", fin: null }], version: 0,
};
const VANCO: Antimicrobien = {
  id: "a-van", code: "VANCO", libelles: { "fr-CA": "Vancomycine" }, abreviation: "VAN", codeAtc: "J01XA01", classeAtc: "J01XA",
  estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [], surveillances: [], version: 0,
};
const BRUNO = { auteur: "Pharm. Bruno Gagnon", modifieLe: "2026-11-10T14:00:00Z" };
const SANS_DESIGNATION = { ...PARAMETRES_DESIGNES, catalogueVoiesId: null, catalogueUnitesId: null, voies: [], unites: [] };

function administrateur(): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = [...TOUTES_PERMISSIONS, "pharmacie.lire", "pharmacie.administrer"];
  return configuration;
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

function rendre(pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]), langue = "fr-CA") {
  return { pharmacie, ...rendreRoute(CHEMIN, { pharmacie, langue, configuration: administrateur() }) };
}

async function ouvrir(nom: string, pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO])) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(pharmacie);
  await utilisateur.click(await screen.findByRole("button", { name: nom }));
  return { utilisateur, ...rendu };
}

async function soumettre(nomBouton: string): Promise<void> {
  await userEvent.setup().click(within(modale()).getByRole("button", { name: nomBouton }));
}

async function fermeture(): Promise<void> {
  await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
}

/** Chaque état de l'écran, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["liste vide", async () => { const rendu = rendre(new PharmacieMemoire()); await screen.findByText(/Aucun antimicrobien/); return rendu; }],
  ["modale de création", () => ouvrir("Nouvel antimicrobien")],
  ["code refusé à la création", async () => {
    const rendu = await ouvrir("Nouvel antimicrobien");
    await rendu.utilisateur.type(within(modale()).getByLabelText("Code"), "PIP TAZO");
    await soumettre("Enregistrer l'antimicrobien");
    await within(modale()).findByText(/Saisissez un code de 1 à 40 caractères/);
    return rendu;
  }],
  ["modale de modification", () => ouvrir("Modifier PIP-TAZO")],
  ["modale des DDD", () => ouvrir("DDD de PIP-TAZO")],
  ["DDD sans catalogues désignés", () => ouvrir("DDD de VANCO", new PharmacieMemoire([VANCO], SANS_DESIGNATION))],
  ["modale de mise sous surveillance", () => ouvrir("Placer VANCO sous surveillance")],
  ["modale de retrait de la surveillance", () => ouvrir("Retirer PIP-TAZO de la surveillance")],
  ["modale des paramètres", () => ouvrir("Modifier les paramètres")],
  ["conflit de version à la modification", async () => {
    const rendu = await ouvrir("Modifier PIP-TAZO");
    rendu.pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);
    await soumettre("Enregistrer la description");
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    return rendu;
  }],
  ["version courante rechargée", async () => {
    const rendu = await ouvrir("Modifier PIP-TAZO");
    rendu.pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);
    await soumettre("Enregistrer la description");
    await soumettre("Recharger la version courante");
    await within(modale()).findByText(/abréviation PTZ-B/);
    return rendu;
  }],
  ["conflit de version des paramètres", async () => {
    const rendu = await ouvrir("Modifier les paramètres");
    rendu.pharmacie.designerParAutrui({ catalogueVoiesId: null, catalogueUnitesId: null }, BRUNO);
    await soumettre("Enregistrer les paramètres");
    await within(modale()).findByRole("button", { name: "Recharger la version courante" });
    return rendu;
  }],
];

describe("PageAntimicrobiens", () => {
  it.each(ETATS)("n'a aucune violation d'accessibilité : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("liste les antimicrobiens avec leur classe, leur DDD en vigueur nommée par les catalogues et leur état", async () => {
    // Act
    rendre(new PharmacieMemoire([VANCO, PIP_TAZO]));

    // Assert
    const lignes = within(await screen.findByRole("table", { name: "Antimicrobiens de l'organisation" })).getAllByRole("row");
    expect(lignes[1]).toHaveTextContent("PIP-TAZO — Pipéracilline-tazobactam");
    expect(lignes[1]).toHaveTextContent("Abréviation : P/T");
    expect(lignes[1]).toHaveTextContent("J01CR05 (classe J01CR)");
    expect(lignes[1]).toHaveTextContent("Intraveineuse : 14 g");
    expect(lignes[1]).toHaveTextContent("Sous surveillance");
    expect(lignes[2]).toHaveTextContent("Non surveillé");
  });

  it("propose de retirer une molécule surveillée et de surveiller les autres", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByRole("button", { name: "Retirer PIP-TAZO de la surveillance" })).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Placer VANCO sous surveillance" })).toBeInTheDocument();
  });

  it("présente les catalogues désignés dans les paramètres", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByText("voie-administration — Voies")).toBeInTheDocument();
    expect(screen.getByText("unite-dose — Unités")).toBeInTheDocument();
  });

  it("reste en lecture seule sans la permission d'administrer", async () => {
    // Act
    rendreRoute(CHEMIN, { pharmacie: new PharmacieMemoire([PIP_TAZO]) });

    // Assert
    expect(await screen.findByRole("table")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Nouvel antimicrobien" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier PIP-TAZO" })).not.toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier les paramètres" })).not.toBeInTheDocument();
  });

  it("indique qu'aucun antimicrobien n'est configuré", async () => {
    // Act
    rendre(new PharmacieMemoire());

    // Assert
    expect(await screen.findByText("Aucun antimicrobien n'est encore configuré pour votre organisation.")).toBeInTheDocument();
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    pharmacie.listerAntimicrobiens = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(pharmacie);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("annonce un refus de lecture des paramètres", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO]);
    pharmacie.lireParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(pharmacie);

    // Assert
    expect(await screen.findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("pagine la liste côté serveur", async () => {
    // Arrange
    const nombreux = Array.from({ length: 11 }, (_, rang) => ({ ...VANCO, id: `a-${String(rang)}`, code: `MOL-${String(rang).padStart(2, "0")}` }));
    const utilisateur = userEvent.setup();
    rendre(new PharmacieMemoire(nombreux));
    await screen.findByText("Page 1 sur 2");

    // Act
    await utilisateur.click(screen.getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await screen.findByText(/MOL-10 — Vancomycine/)).toBeInTheDocument();
  });

  it("ajoute un antimicrobien en normalisant ses codes", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Nouvel antimicrobien", new PharmacieMemoire());
    await utilisateur.type(within(modale()).getByLabelText("Code"), " mero ");
    await utilisateur.type(within(modale()).getByLabelText("Libellé français"), "Méropénem");
    await utilisateur.type(within(modale()).getByLabelText("Libellé anglais (facultatif)"), "Meropenem");
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "MER");
    await utilisateur.type(within(modale()).getByLabelText("Code ATC"), "j01dh02");

    // Act
    await soumettre("Enregistrer l'antimicrobien");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens).toEqual([expect.objectContaining({ code: "MERO", codeAtc: "J01DH02", abreviation: "MER",
      libelles: { "fr-CA": "Méropénem", "en-CA": "Meropenem" } })]);
  });

  it("explique sous le champ un code refusé", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvel antimicrobien");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "PIP TAZO");

    // Act
    await soumettre("Enregistrer l'antimicrobien");

    // Assert
    await waitFor(() => { expect(within(modale()).getByLabelText("Code")).toHaveAccessibleDescription(/Saisissez un code de 1 à 40/); });
  });

  it("annonce un code déjà utilisé", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Nouvel antimicrobien");
    await utilisateur.type(within(modale()).getByLabelText("Code"), "VANCO");

    // Act
    await soumettre("Enregistrer l'antimicrobien");

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Ce code d'antimicrobien est déjà utilisé.");
  });

  it("modifie la description préremplie en gardant les deux langues", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Modifier PIP-TAZO");
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "PTZ");

    // Act
    await soumettre("Enregistrer la description");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]).toEqual(expect.objectContaining({ code: "PIP-TAZO", abreviation: "PTZ",
      libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" } }));
  });

  it("explique une abréviation refusée lors d'une modification", async () => {
    // Arrange
    const { utilisateur } = await ouvrir("Modifier VANCO");
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));

    // Act
    await soumettre("Enregistrer la description");

    // Assert
    await waitFor(() => {
      expect(within(modale()).getByLabelText("Abréviation locale")).toHaveAccessibleDescription(/Saisissez une abréviation/);
    });
  });

  it("préremplit des libellés absents par une saisie vide", async () => {
    // Act
    await ouvrir("Modifier VANCO", new PharmacieMemoire([{ ...VANCO, libelles: {} }]));

    // Assert
    expect(within(modale()).getByLabelText("Libellé français")).toHaveValue("");
    expect(within(modale()).getByLabelText("Libellé anglais (facultatif)")).toHaveValue("");
  });

  it("montre l'historique des DDD avec des dates écrites en toutes lettres", async () => {
    // Act
    await ouvrir("DDD de PIP-TAZO");

    // Assert
    expect(within(modale()).getByText(/Intraveineuse : 14 g, en vigueur dès le/)).toHaveTextContent("1 janvier 2019");
  });

  it("ajoute une DDD dont la voie et l'unité sont choisies dans les catalogues désignés", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("DDD de PIP-TAZO");
    await utilisateur.selectOptions(within(modale()).getByLabelText("Voie d'administration"), "Orale");
    await utilisateur.type(within(modale()).getByLabelText("Quantité"), "12,5");
    await utilisateur.type(within(modale()).getByLabelText("En vigueur à partir du"), "2099-01-01");

    // Act
    await soumettre("Ajouter la DDD");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]?.historiqueDdd.at(-1)).toEqual({ voie: "PO", quantite: 12.5, unite: "G", effetDu: "2099-01-01" });
  });

  it("indique qu'aucune DDD n'est définie et explique une quantité refusée", async () => {
    // Arrange
    await ouvrir("DDD de VANCO");

    // Act
    await soumettre("Ajouter la DDD");

    // Assert
    expect(within(modale()).getByText("Aucune DDD n'est définie.")).toBeInTheDocument();
    await waitFor(() => { expect(within(modale()).getByLabelText("Quantité")).toHaveAccessibleDescription(/Saisissez une quantité/); });
  });

  it("ne propose pas de saisir une DDD tant que les catalogues ne sont pas désignés", async () => {
    // Act
    await ouvrir("DDD de VANCO", new PharmacieMemoire([VANCO], SANS_DESIGNATION));

    // Assert
    expect(within(modale()).getByRole("status")).toHaveTextContent("Désignez d'abord les catalogues des voies et des unités");
    expect(within(modale()).queryByRole("button", { name: "Ajouter la DDD" })).not.toBeInTheDocument();
  });

  it("désigne les catalogues de voies et d'unités", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO], SANS_DESIGNATION);
    const { utilisateur } = await ouvrir("Modifier les paramètres", pharmacie);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des voies d'administration"), "voie-administration — Voies");

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    await fermeture();
    expect(pharmacie.parametres).toEqual(expect.objectContaining({ catalogueVoiesId: "k-voies", catalogueUnitesId: null }));
  });

  it("désigne le catalogue des médicaments de la source et le présente dans les paramètres (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO]);
    const { utilisateur } = await ouvrir("Modifier les paramètres", pharmacie);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des médicaments (correspondances de la source)"),
      "medicament-source — Médicaments de la source");

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    await fermeture();
    expect(pharmacie.parametres).toEqual(expect.objectContaining({ catalogueMedicamentsId: "k-medicaments", version: 1 }));
    expect(await screen.findByText("medicament-source — Médicaments de la source")).toBeInTheDocument();
  });

  it("retire la désignation du catalogue des médicaments (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO], { ...PARAMETRES_DESIGNES, catalogueMedicamentsId: "k-medicaments" });
    const { utilisateur } = await ouvrir("Modifier les paramètres", pharmacie);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des médicaments (correspondances de la source)"), "Aucun");

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    await fermeture();
    expect(pharmacie.parametres.catalogueMedicamentsId).toBeNull();
  });

  it("ne redésigne pas un catalogue des médicaments inchangé (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO]);
    pharmacie.designerCatalogueMedicaments = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    await ouvrir("Modifier les paramètres", pharmacie);

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    await fermeture();
    expect(pharmacie.parametres.version).toBe(1);
  });

  it("annonce une désignation des médicaments refusée, sans enregistrer les voies et les unités (VM-04)", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO]);
    pharmacie.designerCatalogueMedicaments = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    const { utilisateur } = await ouvrir("Modifier les paramètres", pharmacie);
    await utilisateur.selectOptions(within(modale()).getByLabelText("Catalogue des médicaments (correspondances de la source)"),
      "medicament-source — Médicaments de la source");

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
    expect(pharmacie.parametres.version).toBe(0);
  });

  it("annonce une désignation refusée par le serveur", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([VANCO]);
    pharmacie.designerParametres = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));
    await ouvrir("Modifier les paramètres", pharmacie);

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    expect(await within(modale()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("place une molécule sous surveillance à une date", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Placer VANCO sous surveillance");
    await utilisateur.type(within(modale()).getByLabelText("Date"), "2099-12-01");

    // Act
    await soumettre("Placer sous surveillance");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[1]?.surveillances).toEqual([{ debut: "2099-12-01", fin: null }]);
  });

  it("montre les périodes de surveillance avec des dates écrites en toutes lettres", async () => {
    // Act
    await ouvrir("Retirer PIP-TAZO de la surveillance");

    // Assert
    expect(within(modale()).getByText(/Du .*jusqu'au .*\(exclu\)/)).toHaveTextContent("1 janvier 2024");
    expect(within(modale()).getByText(/Depuis le/)).toHaveTextContent("1 janvier 2026");
  });

  it("retire une molécule de la surveillance en gardant ses périodes", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Retirer PIP-TAZO de la surveillance");
    await utilisateur.type(within(modale()).getByLabelText("Date"), "2099-06-01");

    // Act
    await soumettre("Retirer de la surveillance");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]?.surveillances).toEqual([{ debut: "2024-01-01", fin: "2025-01-01" },
      { debut: "2026-01-01", fin: "2099-06-01" }]);
  });

  it("exige la date d'un changement de surveillance", async () => {
    // Arrange
    await ouvrir("Placer VANCO sous surveillance");

    // Act
    await soumettre("Placer sous surveillance");

    // Assert
    await waitFor(() => { expect(within(modale()).getByLabelText("Date")).toHaveAccessibleDescription(/Ce champ est requis/); });
  });

  it("nomme l'auteur de la version courante lors d'une modification concurrente (CA-5, EF-03)", async () => {
    // Arrange
    const { pharmacie } = await ouvrir("Modifier PIP-TAZO");
    pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);

    // Act
    await soumettre("Enregistrer la description");

    // Assert
    const alerte = await within(modale()).findByRole("alert");
    expect(alerte).toHaveTextContent("Pharm. Bruno Gagnon");
    expect(alerte).toHaveTextContent("Votre saisie est conservée");
    expect(pharmacie.antimicrobiens[0]?.abreviation).toBe("PTZ-B");
  });

  it("recharge la version courante sans effacer la saisie et lui donne le focus (CA-5, EF-03)", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Modifier PIP-TAZO");
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "PTZ-A");
    pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);
    await soumettre("Enregistrer la description");
    await within(modale()).findByRole("alert");

    // Act
    await soumettre("Recharger la version courante");

    // Assert
    const rappel = await within(modale()).findByText(/abréviation PTZ-B/);
    expect(within(modale()).getByLabelText("Abréviation locale")).toHaveValue("PTZ-A");
    expect(rappel.parentElement).toHaveFocus();
    expect(within(modale()).queryByRole("alert")).not.toBeInTheDocument();
  });

  it("enregistre la saisie sur la version rechargée (CA-5, EF-03)", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await ouvrir("Modifier PIP-TAZO");
    await utilisateur.clear(within(modale()).getByLabelText("Abréviation locale"));
    await utilisateur.type(within(modale()).getByLabelText("Abréviation locale"), "PTZ-A");
    pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);
    await soumettre("Enregistrer la description");
    await soumettre("Recharger la version courante");
    await within(modale()).findByText(/abréviation PTZ-B/);

    // Act
    await soumettre("Enregistrer la description");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[0]).toEqual(expect.objectContaining({ abreviation: "PTZ-A", version: 2 }));
  });

  it("annonce l'échec de la relecture de la version courante (EF-03)", async () => {
    // Arrange
    const { pharmacie } = await ouvrir("Modifier PIP-TAZO");
    pharmacie.modifierParAutrui("a-pip", "PTZ-B", BRUNO);
    await soumettre("Enregistrer la description");
    await within(modale()).findByRole("alert");
    pharmacie.echouerRelecture(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    await soumettre("Recharger la version courante");

    // Assert
    expect(await within(modale()).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
  });

  it("désigne sur la version rechargée après une désignation concurrente (EF-03)", async () => {
    // Arrange
    const { pharmacie } = await ouvrir("Modifier les paramètres");
    pharmacie.designerParAutrui({ catalogueVoiesId: "k-voies", catalogueUnitesId: null }, BRUNO);
    await soumettre("Enregistrer les paramètres");
    await within(modale()).findByRole("alert");
    await soumettre("Recharger la version courante");
    await within(modale()).findByText("Version courante : voies voie-administration, unités Aucun.");

    // Act
    await soumettre("Enregistrer les paramètres");

    // Assert
    await fermeture();
    expect(pharmacie.parametres).toEqual(expect.objectContaining({ catalogueUnitesId: "k-unites", version: 2 }));
  });

  it("ferme une modale sans rien enregistrer", async () => {
    // Arrange
    const { pharmacie } = await ouvrir("Modifier VANCO");

    // Act
    await soumettre("Fermer");

    // Assert
    await fermeture();
    expect(pharmacie.antimicrobiens[1]).toEqual(VANCO);
  });

  it("présente l'écran en anglais avec les libellés, les nombres et les dates en anglais", async () => {
    // Arrange
    const revise = { ...PIP_TAZO, dddEnVigueur: [{ voie: "IV", quantite: 12.5, unite: "G", effetDu: "2026-01-01" }] };

    // Act
    rendre(new PharmacieMemoire([revise]), "en-CA");

    // Assert
    expect(await screen.findByRole("heading", { level: 1, name: "Antimicrobials" })).toBeInTheDocument();
    expect(await screen.findByText(/PIP-TAZO — Piperacillin-tazobactam/)).toBeInTheDocument();
    expect(screen.getByText("Intravenous: 12.5 g")).toBeInTheDocument();
  });
});
