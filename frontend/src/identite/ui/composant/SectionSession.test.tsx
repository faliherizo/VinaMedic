import { screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { violations } from "../../../test/accessibilite";
import { AccesMemoire } from "../../../test/AccesMemoire";
import { rendreRoute } from "../../../test/rendu";

async function section() {
  const acces = new AccesMemoire();
  const utilisateur = userEvent.setup();
  const rendu = rendreRoute("/administration/acces", { acces });
  const zone = (await screen.findByRole("heading", { name: "Fin de session" }, { timeout: 5000 })).closest("section") ?? document.body;
  const champ = await within(zone).findByLabelText("Délai d'inactivité (minutes)");
  return { acces, utilisateur, zone, champ, ...rendu };
}

describe("Fin de session après inactivité (B.8.3, ST-25)", () => {
  it("enregistre le délai d'inactivité du tenant", async () => {
    // Arrange
    const { acces, utilisateur, zone, champ, container } = await section();
    expect(champ).toHaveValue(30);
    await utilisateur.clear(champ);
    await utilisateur.type(champ, "45");

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Enregistrer le délai" }));

    // Assert
    expect(await within(zone).findByRole("status")).toHaveTextContent("Délai enregistré.");
    expect(acces.inactiviteMinutes).toBe(45);
    expect(await violations(container)).toEqual([]);
  });

  it("explique un délai hors bornes", async () => {
    // Arrange
    const { utilisateur, zone, champ, container } = await section();
    await utilisateur.clear(champ);

    // Act
    await utilisateur.click(within(zone).getByRole("button", { name: "Enregistrer le délai" }));

    // Assert
    expect(await within(zone).findAllByText("Saisissez un délai d'inactivité de 5 à 480 minutes")).not.toHaveLength(0);
    expect(await violations(container)).toEqual([]);
  });

  it("annonce un refus de lecture du délai", async () => {
    // Arrange
    const acces = new AccesMemoire();
    acces.estSessionRefusee = true;

    // Act
    rendreRoute("/administration/acces", { acces });

    // Assert
    const zone = (await screen.findByRole("heading", { name: "Fin de session" }, { timeout: 5000 })).closest("section") ?? document.body;
    expect(await within(zone).findByText("Vous n'avez pas la permission pour cette action.")).toBeInTheDocument();
    expect(within(zone).queryByLabelText("Délai d'inactivité (minutes)")).not.toBeInTheDocument();
  });
});
