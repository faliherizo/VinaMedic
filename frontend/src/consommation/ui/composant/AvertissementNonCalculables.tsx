import { useId } from "react";
import { useTranslation } from "react-i18next";
import { useDimensionsConsommation } from "../../application/cas-utilisation/useConsommation";
import type { NonCalculable } from "../../domaine/modele/Consommation";
import { libellesMolecules } from "../../domaine/regle/resultat";

/**
 * Administrations non calculables (CA-4), jamais ignorées en silence : le texte nomme le motif, le nombre, les molécules et l'effet
 * sur chaque indicateur ; la bordure le double sans le remplacer (1.4.1).
 */
export function AvertissementNonCalculables({ nonCalculables }: { readonly nonCalculables: readonly NonCalculable[] }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const connues = useDimensionsConsommation().data?.molecules ?? [];
  return (
    <section aria-labelledby={titre} className="avertissement">
      <h3 id={titre}>{t("consommation.nonCalculables.titre")}</h3>
      <p>{t("consommation.nonCalculables.introduction")}</p>
      <ul>
        {nonCalculables.map((nonCalculable) => (
          <li key={nonCalculable.motif}>
            {t("consommation.nonCalculables.ligne", { count: nonCalculable.administrations,
              motif: t(`consommation.nonCalculables.motif.${nonCalculable.motif}`),
              molecules: libellesMolecules(nonCalculable.molecules, connues, i18n.language),
              effet: t(`consommation.nonCalculables.effet.${nonCalculable.motif}`) })}
          </li>
        ))}
      </ul>
    </section>
  );
}
