import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PharmacieMemoire } from "../../../test/PharmacieMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";

const CHEMIN = "/administration/antimicrobiens";
const MOTIF = "DDD saisie par erreur : 14 g au lieu de 1,4 g";
const IV_2019 = { voie: "IV", quantite: 14, unite: "G", effetDu: "2019-01-01" };
const IV_2030 = { voie: "IV", quantite: 12.5, unite: "G", effetDu: "2030-01-01" };
const PIP_TAZO: Antimicrobien = {
  id: "a-pip", code: "PIP-TAZO", libelles: { "fr-CA": "Pipéracilline-tazobactam" }, abreviation: "P/T", codeAtc: "J01CR05",
  classeAtc: "J01CR", estSousSurveillance: true, dddEnVigueur: [IV_2019], historiqueDdd: [IV_2019, IV_2030],
  surveillances: [{ debut: "2026-01-01", fin: "2027-06-01" }], version: 4,
};
const VANCO: Antimicrobien = {
  id: "a-van", code: "VANCO", libelles: { "fr-CA": "Vancomycine" }, abreviation: "VAN", codeAtc: "J01XA01", classeAtc: "J01XA",
  estSousSurveillance: false, dddEnVigueur: [], historiqueDdd: [], surveillances: [], version: 0,
};

function configuration(permissions: readonly string[]): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "pharmacie.lire", ...permissions];
  return memoire;
}

function rendre(pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]), permissions = ["pharmacie.reprendre"]) {
  return { pharmacie, ...rendreRoute(CHEMIN, { pharmacie, langue: "fr-CA", configuration: configuration(permissions) }) };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function ouvrir(code = "PIP-TAZO", pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO])) {
  const utilisateur = userEvent.setup();
  const rendu = rendre(pharmacie);
  await utilisateur.click(await screen.findByRole("button", { name: `Reprendre une saisie de ${code}` }));
  return { utilisateur, ...rendu };
}

async function choisir(nom: RegExp) {
  const rendu = await ouvrir();
  await rendu.utilisateur.click(within(modale()).getByRole("button", { name: nom }));
  return rendu;
}

async function motiver(utilisateur: ReturnType<typeof userEvent.setup>, motif: string, confirmer: string): Promise<void> {
  await utilisateur.type(within(modale()).getByLabelText("Motif"), motif);
  await utilisateur.click(within(modale()).getByRole("button", { name: confirmer }));
}

/** Chaque état de la reprise, atteint par l'utilisateur, pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["reprises proposées", () => ouvrir()],
  ["aucune reprise possible", () => ouvrir("VANCO")],
  ["correction d'une DDD", () => choisir(/Corriger la DDD/)],
  ["motif refusé", async () => {
    const rendu = await choisir(/Annuler la DDD à venir/);
    await motiver(rendu.utilisateur, "court", "Annuler la DDD");
    await within(modale()).findAllByText(/Le motif doit compter de 10 à 500 caractères/);
    return rendu;
  }],
  ["journal rempli", async () => {
    const pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]);
    await pharmacie.reprendre("a-pip", { proposee: { nature: "ANNULATION_DDD", ddd: IV_2030 }, motif: MOTIF, quantite: "", unite: "" }, 4);
    const rendu = await ouvrir("PIP-TAZO", pharmacie);
    await within(modale()).findByText(/DDD annulée/);
    return rendu;
  }],
];

describe("PageAntimicrobiens — reprise motivée d'une saisie (VM-01-R)", () => {
  it.each(ETATS)("n'a aucune violation d'accessibilité : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const releve = await violations(container);

    // Assert
    expect(releve).toEqual([]);
  });

  it("propose de corriger la DDD en vigueur, d'annuler la DDD à venir et le retrait programmé", async () => {
    // Act
    await ouvrir();

    // Assert
    const boutons = within(modale()).getAllByRole("button").map((bouton) => bouton.textContent);
    expect(boutons.filter((texte) => /Corriger la DDD|Annuler la DDD à venir|Annuler le retrait/.test(texte))).toHaveLength(3);
  });

  it("dit qu'il n'y a rien à reprendre pour une molécule sans DDD ni retrait programmé", async () => {
    // Act
    await ouvrir("VANCO");

    // Assert
    expect(within(modale()).getByText(/Aucune saisie à reprendre/)).toBeInTheDocument();
  });

  it("annule la DDD à venir avec un motif, sur la version lue, puis ferme la modale", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await choisir(/Annuler la DDD à venir/);

    // Act
    await motiver(utilisateur, MOTIF, "Annuler la DDD");

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pharmacie.antimicrobiens.find((antimicrobien) => antimicrobien.id === "a-pip")?.historiqueDdd).toEqual([IV_2019]);
    expect(pharmacie.reprises["a-pip"]?.[0]?.motif).toBe(MOTIF);
  });

  it("corrige la DDD en vigueur avec la quantité saisie", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await choisir(/Corriger la DDD/);
    await utilisateur.clear(within(modale()).getByLabelText("Quantité"));
    await utilisateur.type(within(modale()).getByLabelText("Quantité"), "1,4");

    // Act
    await motiver(utilisateur, MOTIF, "Corriger la DDD");

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pharmacie.antimicrobiens.find((antimicrobien) => antimicrobien.id === "a-pip")?.dddEnVigueur).toEqual([{ ...IV_2019,
      quantite: 1.4 }]);
  });

  it("propose la quantité et l'unité enregistrées à la correction", async () => {
    // Act
    await choisir(/Corriger la DDD/);

    // Assert
    expect(within(modale()).getByLabelText("Quantité")).toHaveValue("14");
    expect(within(modale()).getByLabelText("Unité")).toHaveValue("G");
  });

  it("annule le retrait programmé : la molécule reste surveillée", async () => {
    // Arrange
    const { utilisateur, pharmacie } = await choisir(/Annuler le retrait/);

    // Act
    await motiver(utilisateur, MOTIF, "Annuler le retrait");

    // Assert
    await waitFor(() => { expect(screen.queryByRole("dialog")).not.toBeInTheDocument(); });
    expect(pharmacie.antimicrobiens.find((antimicrobien) => antimicrobien.id === "a-pip")?.surveillances.at(-1)?.fin).toBeNull();
  });

  it("annonce le motif refusé sur son champ, sans fermer la modale", async () => {
    // Arrange
    const { utilisateur } = await choisir(/Annuler la DDD à venir/);

    // Act
    await motiver(utilisateur, "court", "Annuler la DDD");

    // Assert
    expect(await within(modale()).findByLabelText("Motif")).toHaveAttribute("aria-invalid", "true");
  });

  it("revient à la liste des reprises", async () => {
    // Arrange
    const { utilisateur } = await choisir(/Corriger la DDD/);

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Choisir une autre reprise" }));

    // Assert
    expect(within(modale()).getByRole("button", { name: /Annuler le retrait/ })).toBeInTheDocument();
  });

  it("présente le journal : la correction, l'avant et l'après, le motif et l'auteur", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]);
    await pharmacie.reprendre("a-pip", { proposee: { nature: "CORRECTION_DDD", ddd: IV_2019 }, motif: MOTIF, quantite: "1,4",
      unite: "G" }, 4);

    // Act
    await ouvrir("PIP-TAZO", pharmacie);

    // Assert
    const entree = await within(modale()).findByText(/DDD corrigée/);
    expect(entree.closest("li")).toHaveTextContent(/14 g.*→.*1,4 g/);
    expect(entree.closest("li")).toHaveTextContent(`Motif : ${MOTIF} — par Pharm. Rose Tremblay`);
  });

  it("nomme l'annulation d'un retrait et sa fin effacée au journal, auteur inconnu compris", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]);
    pharmacie.reprises = { "a-pip": [{ nature: "ANNULATION_RETRAIT", voie: null, date: "2026-01-01", avant: null, apres: null,
      finAvant: "2027-06-01", motif: MOTIF, auteur: null, le: "2026-12-02T15:00:00Z" }] };

    // Act
    await ouvrir("PIP-TAZO", pharmacie);

    // Assert
    const entree = await within(modale()).findByText(/Retrait de surveillance annulé/);
    expect(entree.closest("li")).toHaveTextContent("fin programmée effacée : 1 juin 2027");
    expect(entree.closest("li")).toHaveTextContent("par une personne qui n'a plus de compte");
  });

  it("annonce un journal des reprises illisible sans fermer la reprise", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire([PIP_TAZO, VANCO]);
    pharmacie.estJournalRepriseEnPanne = true;

    // Act
    await ouvrir("PIP-TAZO", pharmacie);

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
    expect(modale()).toBeInTheDocument();
  });

  it("dit que le journal est vide", async () => {
    // Act
    await ouvrir();

    // Assert
    expect(await within(modale()).findByText("Aucune reprise jusqu'ici.")).toBeInTheDocument();
  });

  it("ne propose pas de reprise sans la permission de reprendre", async () => {
    // Act
    rendre(new PharmacieMemoire([PIP_TAZO]), ["pharmacie.administrer"]);

    // Assert
    await screen.findByRole("table");
    expect(screen.queryByRole("button", { name: /Reprendre une saisie/ })).not.toBeInTheDocument();
  });

  it("propose seulement la reprise à qui peut reprendre sans administrer", async () => {
    // Act
    rendre();

    // Assert
    expect(await screen.findByRole("button", { name: "Reprendre une saisie de PIP-TAZO" })).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Modifier PIP-TAZO" })).not.toBeInTheDocument();
  });
});
