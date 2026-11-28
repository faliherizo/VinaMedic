import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { PatientMemoire } from "../../../test/PatientMemoire";
import { PharmacieMemoire } from "../../../test/PharmacieMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { AdministrationPatient } from "../../domaine/modele/Administration";

const PATIENT = { id: "p-1", nom: "Tremblay", prenom: "Jeanne", dateNaissance: "1985-04-12", etatIdentite: "PROVISOIRE" as const,
  identifiants: [], sexeId: null };
const PIP_TAZO: AdministrationPatient = {
  id: "ad-1", antimicrobienCode: "PIP-TAZO", abreviation: "P/T",
  libelles: { "fr-CA": "Pipéracilline-tazobactam", "en-CA": "Piperacillin-tazobactam" }, quantite: 4.5, unite: "G", voie: "IV",
  administreeLe: "2026-11-27T08:00:00", jour: "2026-11-27", frequence: "Q8H", etat: "EN_VIGUEUR",
};
const VANCO_ANNULEE: AdministrationPatient = {
  ...PIP_TAZO, id: "ad-2", antimicrobienCode: "VANCO", abreviation: "VAN", libelles: { "fr-CA": "Vancomycine" }, quantite: 1250,
  unite: "MG", administreeLe: "2026-11-26T20:00:00", jour: "2026-11-26", frequence: null, etat: "ANNULEE",
};
const REMPLACEE: AdministrationPatient = { ...PIP_TAZO, id: "ad-0", administreeLe: "2026-11-25T08:00:00", etat: "REMPLACEE" };

function lecteur(permissions: readonly string[] = [...TOUTES_PERMISSIONS, "pharmacie.administration.lire"]): ConfigurationMemoire {
  const configuration = new ConfigurationMemoire();
  configuration.permissions = permissions;
  return configuration;
}

function pharmacieAvec(administrations: readonly AdministrationPatient[]): PharmacieMemoire {
  const pharmacie = new PharmacieMemoire();
  pharmacie.administrations = { "p-1": administrations };
  return pharmacie;
}

function rendre(pharmacie: PharmacieMemoire, options: { readonly langue?: string; readonly configuration?: ConfigurationMemoire } = {}) {
  return rendreRoute("/patients/p-1", { patients: new PatientMemoire([PATIENT]), pharmacie,
    configuration: options.configuration ?? lecteur(), langue: options.langue ?? "fr-CA" });
}

async function section(): Promise<HTMLElement> {
  return screen.findByRole("region", { name: "Antibiotiques administrés" });
}

function nAdministrations(nombre: number): readonly AdministrationPatient[] {
  return Array.from({ length: nombre }, (_, rang) => ({ ...PIP_TAZO, id: `ad-${String(rang).padStart(2, "0")}`,
    administreeLe: `2026-11-${String(rang + 1).padStart(2, "0")}T08:00:00` }));
}

describe("SectionAdministrations", () => {
  it("liste les administrations de la plus récente à la plus ancienne, état écrit en toutes lettres (CA-8, CA-10)", async () => {
    // Act
    const { container } = rendre(pharmacieAvec([REMPLACEE, PIP_TAZO, VANCO_ANNULEE]));

    // Assert
    const tableau = await within(await section()).findByRole("table", { name: "Antibiotiques administrés, du plus récent au plus ancien" });
    const lignes = within(tableau).getAllByRole("row");
    expect(within(tableau).getAllByRole("columnheader").map((entete) => entete.textContent))
      .toEqual(["Administré le", "Molécule", "Quantité", "Voie", "Fréquence", "État"]);
    expect(lignes[1]).toHaveTextContent("P/T — Pipéracilline-tazobactam");
    expect(lignes[1]).toHaveTextContent("4,5 G");
    expect(lignes[1]).toHaveTextContent("IVQ8HEn vigueur");
    expect(lignes[2]).toHaveTextContent("VAN — Vancomycine");
    expect(lignes[2]).toHaveTextContent(/1\s250 MG/);
    expect(lignes[2]).toHaveTextContent("Non transmise");
    expect(lignes[2]).toHaveTextContent("Annulée par la source");
    expect(lignes[3]).toHaveTextContent("Remplacée par une correction");
    expect(await violations(container)).toEqual([]);
  });

  it("écrit la date-heure administrée selon la langue", async () => {
    // Act
    rendre(pharmacieAvec([PIP_TAZO]), { langue: "en-CA" });

    // Assert
    const region = await screen.findByRole("region", { name: "Administered antibiotics" });
    const ligne = (await within(region).findAllByRole("row"))[1];
    expect(ligne).toHaveTextContent(new Intl.DateTimeFormat("en-CA", { dateStyle: "medium", timeStyle: "short" })
      .format(new Date(2026, 10, 27, 8, 0)));
    expect(ligne).toHaveTextContent("P/T — Piperacillin-tazobactam");
    expect(ligne).toHaveTextContent("Current");
  });

  it("indique qu'aucune administration n'a été reçue", async () => {
    // Act
    const { container } = rendre(pharmacieAvec([]));

    // Assert
    expect(await within(await section()).findByText("Aucune administration d'antibiotique reçue pour cet usager.")).toBeInTheDocument();
    expect(await violations(container)).toEqual([]);
  });

  it("annonce le chargement", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    pharmacie.listerAdministrations = () => new Promise(() => undefined);

    // Act
    const { container } = rendre(pharmacie);

    // Assert
    expect(within(await section()).getByRole("status")).toHaveTextContent("Chargement…");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un usager introuvable par l'alerte commune", async () => {
    // Act
    const { container } = rendre(new PharmacieMemoire());

    // Assert
    expect(await within(await section()).findByRole("alert")).toHaveTextContent("Cet usager est introuvable.");
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture", async () => {
    // Arrange
    const pharmacie = new PharmacieMemoire();
    pharmacie.listerAdministrations = () => Promise.reject(new ErreurApi(403, "commun.securite.acces-refuse"));

    // Act
    rendre(pharmacie);

    // Assert
    expect(await within(await section()).findByRole("alert")).toHaveTextContent("Vous n'avez pas la permission pour cette action.");
  });

  it("pagine la liste côté serveur", async () => {
    // Arrange
    const utilisateur = userEvent.setup();
    const { container } = rendre(pharmacieAvec(nAdministrations(12)));
    const region = await section();
    await within(region).findByRole("table");

    // Act
    await utilisateur.click(within(region).getByRole("button", { name: "Page suivante" }));

    // Assert
    expect(await within(region).findByText("Page 2 sur 2")).toBeInTheDocument();
    expect(within(region).getAllByRole("row")).toHaveLength(3);
    expect(await violations(container)).toEqual([]);
  });

  it("n'est pas proposée sans la permission de lire les administrations", async () => {
    // Act
    rendre(pharmacieAvec([PIP_TAZO]), { configuration: lecteur(TOUTES_PERMISSIONS) });

    // Assert
    expect(await screen.findByRole("region", { name: "Parcours" })).toBeInTheDocument();
    expect(screen.queryByRole("region", { name: "Antibiotiques administrés" })).not.toBeInTheDocument();
  });
});
