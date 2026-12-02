import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import type { TableauRapport } from "../../domaine/modele/Rapport";
import { graphiqueDu, mesuresDu, proportion } from "../../domaine/regle/graphique";

/** Choix de la mesure tracée (VM-15b), proposé seulement quand le tableau en compte plusieurs. */
function ChoixMesure({ mesures, choisie, onChoisir }: { readonly mesures: readonly string[]; readonly choisie: string;
  readonly onChoisir: (mesure: string) => void }) {
  const { t } = useTranslation();
  const id = useId();
  if (mesures.length < 2) return null;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("rapport.graphique.mesure")}</label>
      <select id={id} value={choisie} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
        {mesures.map((mesure) => <option key={mesure} value={mesure}>{t(`rapport.colonne.${mesure}`)}</option>)}
      </select>
    </div>
  );
}

/**
 * Graphique du rapport (EF-07) : barres horizontales de la mesure choisie (la première par défaut), chacune libellée et chiffrée en
 * texte (jamais la seule longueur, 1.4.1) ; le tableau qui suit en est l'alternative complète (1.1.1). La barre est un rectangle SVG
 * dimensionné par attribut : aucun style en ligne, que la politique de sécurité du contenu refuserait.
 */
export function GraphiqueRapport({ tableau }: { readonly tableau: TableauRapport }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const [choisie, setChoisie] = useState("");
  const graphique = graphiqueDu(tableau, choisie);
  if (graphique === null) return null;
  const nombre = new Intl.NumberFormat(i18n.language);
  return (
    <figure className="graphique-rapport" aria-labelledby={titre}>
      <figcaption id={titre}>{t("rapport.graphique.titre", { mesure: t(`rapport.colonne.${graphique.mesure}`) })}</figcaption>
      <ChoixMesure mesures={mesuresDu(tableau)} choisie={graphique.mesure} onChoisir={setChoisie} />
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
