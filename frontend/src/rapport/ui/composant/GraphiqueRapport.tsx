import { useId } from "react";
import { useTranslation } from "react-i18next";
import type { TableauRapport } from "../../domaine/modele/Rapport";
import { graphiqueDu, proportion } from "../../domaine/regle/graphique";

/**
 * Graphique du rapport (EF-07) : barres horizontales de la première mesure, chacune libellée et chiffrée en texte (jamais la seule
 * longueur, 1.4.1) ; le tableau qui suit en est l'alternative complète (1.1.1). La barre est un rectangle SVG dimensionné par attribut :
 * aucun style en ligne, que la politique de sécurité du contenu refuserait.
 */
export function GraphiqueRapport({ tableau }: { readonly tableau: TableauRapport }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const graphique = graphiqueDu(tableau);
  if (graphique === null) return null;
  const nombre = new Intl.NumberFormat(i18n.language);
  return (
    <figure className="graphique-rapport" aria-labelledby={titre}>
      <figcaption id={titre}>{t("rapport.graphique.titre", { mesure: t(`rapport.colonne.${graphique.mesure}`) })}</figcaption>
      <ol>
        {graphique.barres.map((barre, rang) => (
          <li key={`${barre.libelle}-${String(rang)}`}>
            <span className="libelle-barre">{barre.libelle}</span>
            <svg className="piste-barre" viewBox="0 0 100 1" preserveAspectRatio="none" aria-hidden="true" focusable="false">
              <rect width={proportion(barre.valeur, graphique.maximum)} height="1" />
            </svg>
            <span className="valeur-barre">{nombre.format(barre.valeur)}</span>
          </li>
        ))}
      </ol>
    </figure>
  );
}
