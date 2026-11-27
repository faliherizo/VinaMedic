import AxeBuilder from "@axe-core/playwright";
import { expect, type Page } from "./session";

const CIBLE_MINIMALE = 44;

/**
 * Exigences permanentes d'interface (CLAUDE.md, normes §7) sur l'état courant de la page : WCAG 2.2 AA (axe-core), aucun
 * défilement horizontal, cibles interactives visibles d'au moins 44 px de haut.
 */
export async function verifierConformite(page: Page): Promise<void> {
  const analyse = await new AxeBuilder({ page }).withTags(["wcag2a", "wcag2aa", "wcag21aa", "wcag22aa"]).analyze();
  expect(analyse.violations.map((violation) => `${violation.id} : ${violation.help}`)).toEqual([]);
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(true);
  const petites = await page.locator("button:visible, a:visible, input:visible, textarea:visible, select:visible")
    .evaluateAll((elements, minimum) => elements.filter((element) => element.getBoundingClientRect().height < minimum)
      .map((element) => element.outerHTML.slice(0, 80)), CIBLE_MINIMALE);
  expect(petites).toEqual([]);
}
