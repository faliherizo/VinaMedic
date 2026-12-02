import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { ConfigurationMemoire, TOUTES_PERMISSIONS } from "../../../test/ConfigurationMemoire";
import { RapportMemoire } from "../../../test/RapportMemoire";
import { rendreRoute } from "../../../test/rendu";
import type { ModeleRapport } from "../../domaine/modele/Rapport";

const CHEMIN = "/administration/modeles-rapport";
const MODELE: ModeleRapport = { id: "modele-1", code: "INTERVENTIONS-7J", libelles: { "fr-CA": "Interventions", "en-CA": "Interventions EN" },
  type: "INTERVENTIONS", filtres: { types: ["ARRET"] }, regroupement: "TYPE_RESULTAT", periode: { joursGlissants: 7 }, version: 0 };
const FIXE: ModeleRapport = { ...MODELE, id: "modele-2", code: "T1", libelles: { "fr-CA": "Premier trimestre" }, filtres: {},
  periode: { du: "2026-01-01", au: "2026-03-31" } };

function configuration(): ConfigurationMemoire {
  const memoire = new ConfigurationMemoire();
  memoire.permissions = [...TOUTES_PERMISSIONS, "rapport.modeles.administrer"];
  return memoire;
}

function rendre(rapport = new RapportMemoire([MODELE, FIXE]), langue = "fr-CA") {
  return { rapport, utilisateur: userEvent.setup(), ...rendreRoute(CHEMIN, { rapport, configuration: configuration(), langue }) };
}

function modale(): HTMLElement {
  return screen.getByRole("dialog");
}

async function creer(code: string) {
  const rendu = rendre(new RapportMemoire());
  await rendu.utilisateur.click(await screen.findByRole("button", { name: "Nouveau rapport préconfiguré" }));
  await rendu.utilisateur.type(within(modale()).getByLabelText("Code"), code);
  await rendu.utilisateur.type(within(modale()).getByLabelText("Libellé (français)"), "Alertes du mois");
  await rendu.utilisateur.selectOptions(within(modale()).getByLabelText("Type de rapport"), "ALERTES");
  await rendu.utilisateur.click(await within(modale()).findByRole("checkbox", { name: "Durée de traitement" }));
  await rendu.utilisateur.click(within(modale()).getByRole("checkbox", { name: "Dose" }));
  await rendu.utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));
  return rendu;
}

/** Chaque état de l'écran pour un contrôle axe-core distinct. */
const ETATS: readonly (readonly [string, () => Promise<{ container: HTMLElement }>])[] = [
  ["liste", async () => { const rendu = rendre(); await screen.findByRole("table"); return rendu; }],
  ["création refusée", async () => { const rendu = await creer("bas"); await within(modale()).findByRole("alert"); return rendu; }],
  ["modification", async () => {
    const rendu = rendre();
    await rendu.utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport T1" }));
    return rendu;
  }],
];

describe("rapports préconfigurés (VM-15, EF-05)", () => {
  it.each(ETATS)("n'a aucune violation axe-core : %s", async (_etat, atteindre) => {
    // Arrange
    const { container } = await atteindre();

    // Act
    const constat = await violations(container);

    // Assert
    expect(constat).toEqual([]);
  });

  it("liste les rapports, leur type et leur période, dans la langue de la personne", async () => {
    // Act
    rendre(undefined, "en-CA");

    // Assert
    const glissant = (await screen.findByRole("cell", { name: "INTERVENTIONS-7J" })).closest("tr");
    expect(glissant).toHaveTextContent("Interventions EN");
    expect(glissant).toHaveTextContent("The last 7 days");
    expect(screen.getByRole("cell", { name: "T1" }).closest("tr")).toHaveTextContent("From 2026-01-01 to 2026-03-31");
  });

  it("crée un rapport préconfiguré à filtres multiples et période glissante", async () => {
    // Act
    const { rapport } = await creer("ALERTES-30J");

    // Assert
    expect(await screen.findByRole("cell", { name: "ALERTES-30J" })).toBeInTheDocument();
    expect(rapport.modeles[0]).toMatchObject({ code: "ALERTES-30J", type: "ALERTES", filtres: { regles: ["DUREE", "DOSE"] },
      regroupement: "REGLE", periode: { joursGlissants: 30 }, libelles: { "fr-CA": "Alertes du mois" } });
  });

  it("nomme sous le champ un code refusé", async () => {
    // Act
    await creer("bas");

    // Assert
    expect(await within(modale()).findByText(/Code invalide/)).toBeInTheDocument();
  });

  it("modifie un rapport en période fixe sur sa version lue, sans changer son code", async () => {
    // Arrange
    const { utilisateur, rapport } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport INTERVENTIONS-7J" }));
    expect(await within(modale()).findByRole("checkbox", { name: "Arrêt du traitement" })).toBeChecked();
    await utilisateur.clear(within(modale()).getByLabelText("Derniers jours (période glissante)"));
    await utilisateur.type(within(modale()).getByLabelText("Du"), "2026-04-01");
    await utilisateur.type(within(modale()).getByLabelText("Au"), "2026-06-30");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await screen.findByText("Du 2026-04-01 au 2026-06-30")).toBeInTheDocument();
    expect(rapport.modeles[0]).toMatchObject({ code: "INTERVENTIONS-7J", version: 1, periode: { du: "2026-04-01", au: "2026-06-30" },
      libelles: { "fr-CA": "Interventions", "en-CA": "Interventions EN" } });
  });

  it("garde cochée une valeur retirée du référentiel et nomme sous son filtre le refus du serveur (VM-15b)", async () => {
    // Arrange
    const resistance: ModeleRapport = { ...MODELE, code: "R1", type: "RESISTANCE", filtres: { organismes: ["pas-un-uuid"] },
      regroupement: "ORGANISME_ANTIMICROBIEN" };
    const { utilisateur } = rendre(new RapportMemoire([resistance]));
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport R1" }));
    await within(modale()).findByRole("checkbox", { name: "pas-un-uuid", checked: true });

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale()).findByRole("group", { name: "Organismes", description: "Identifiant d'organisme invalide." }))
      .toBeInTheDocument();
  });

  it("rouvre une période fixe dans ses dates et un autre type sans ses filtres", async () => {
    // Arrange
    const { utilisateur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport T1" }));
    expect(await within(modale()).findByRole("checkbox", { name: "Arrêt du traitement" })).not.toBeChecked();

    // Act
    await utilisateur.selectOptions(within(modale()).getByLabelText("Type de rapport"), "RESISTANCE");

    // Assert
    expect(within(modale()).getByLabelText("Du")).toHaveValue("2026-01-01");
    expect(within(modale()).getByLabelText("Derniers jours (période glissante)")).toHaveValue(null);
    expect(await within(modale()).findByRole("checkbox", { name: "Escherichia coli" })).not.toBeChecked();
    expect(within(modale()).getByLabelText("Libellé (anglais)")).toHaveValue("");
  });

  it("refuse une modification sur une version dépassée", async () => {
    // Arrange
    const { utilisateur, rapport } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport T1" }));
    rapport.modifierParAutrui("modele-2");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale()).findByRole("alert")).toBeInTheDocument();
    expect(rapport.modeles[1]?.version).toBe(1);
  });

  it("nomme sous la période une période glissante refusée", async () => {
    // Arrange
    const { utilisateur } = rendre();
    await utilisateur.click(await screen.findByRole("button", { name: "Modifier le rapport INTERVENTIONS-7J" }));
    await utilisateur.clear(within(modale()).getByLabelText("Derniers jours (période glissante)"));
    await utilisateur.type(within(modale()).getByLabelText("Derniers jours (période glissante)"), "400");

    // Act
    await utilisateur.click(within(modale()).getByRole("button", { name: "Enregistrer" }));

    // Assert
    expect(await within(modale()).findByText(/au plus 366 jours/)).toBeInTheDocument();
  });

  it("annonce une liste indisponible", async () => {
    // Arrange
    const rapport = new RapportMemoire();
    rapport.estEnPanne = true;

    // Act
    rendre(rapport);

    // Assert
    expect(await screen.findByRole("alert")).toBeInTheDocument();
  });
});
