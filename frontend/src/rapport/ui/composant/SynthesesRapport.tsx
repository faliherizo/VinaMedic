import { useTranslation } from "react-i18next";
import type { SyntheseRapport } from "../../domaine/modele/Rapport";

/**
 * Synthèses du rapport (VM-16, ADR 0056) : chaque coefficient avec son nombre de points, « non calculable » sous trois points ou sans
 * variance ; rappel qu'une corrélation n'est pas une causalité.
 */
export function SynthesesRapport({ syntheses }: { readonly syntheses: readonly SyntheseRapport[] }) {
  const { t, i18n } = useTranslation();
  if (syntheses.length === 0) return null;
  const nombre = new Intl.NumberFormat(i18n.language, { minimumFractionDigits: 2 });
  return (
    <section aria-labelledby="syntheses-rapport-titre">
      <h3 id="syntheses-rapport-titre">{t("rapport.syntheses.titre")}</h3>
      <ul>
        {syntheses.map((synthese) => (
          <li key={synthese.code}>
            {t(`rapport.synthese.${synthese.code}`, { valeur: synthese.valeur === null ? t("rapport.nonCalculable")
              : nombre.format(Number(synthese.valeur)), count: synthese.points })}
          </li>
        ))}
      </ul>
      <p>{t("rapport.syntheses.causalite")}</p>
    </section>
  );
}
