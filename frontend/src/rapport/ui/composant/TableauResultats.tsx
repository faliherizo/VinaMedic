import { useId, useState } from "react";
import { useTranslation } from "react-i18next";
import { decouper } from "../../../commun/domaine/regle/pagination";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import type { ColonneRapport, TableauRapport } from "../../domaine/modele/Rapport";

/** Une région qui défile doit recevoir le focus pour que le clavier la fasse défiler (2.1.1, règle axe « scrollable-region-focusable »). */
const REGION_DEFILANTE_FOCALISABLE = 0;

function Cellule({ colonne, valeur }: { readonly colonne: ColonneRapport | undefined; readonly valeur: string }) {
  const { t, i18n } = useTranslation();
  if (colonne?.nature !== "NOMBRE") return <td>{valeur}</td>;
  if (valeur === "") {
    return (
      <td className="nombre">
        <span aria-hidden="true">{t("rapport.tiret")}</span>
        <span className="visuellement-masque">{t("rapport.nonCalculable")}</span>
      </td>
    );
  }
  return <td className="nombre">{new Intl.NumberFormat(i18n.language).format(Number(valeur))}</td>;
}

/** Lignes du rapport, paginées par dix ; colonnes libellées dans la langue de la personne, nombres alignés et formatés. */
export function TableauResultats({ tableau }: { readonly tableau: TableauRapport }) {
  const { t } = useTranslation();
  const titre = useId();
  const [page, setPage] = useState(1);
  const decoupe = decouper(tableau.lignes, page);
  return (
    <>
      <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
        <table className="tableau-rapport">
          <caption id={titre}>{t("rapport.tableau", { type: t(`rapport.type.${tableau.type}`) })}</caption>
          <thead>
            <tr>
              {tableau.colonnes.map((colonne) => (
                <th key={colonne.code} scope="col" className={colonne.nature === "NOMBRE" ? "nombre" : undefined}>
                  {t(`rapport.colonne.${colonne.code}`)}
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {decoupe.visibles.map((ligne, rang) => (
              <tr key={`${String(decoupe.page)}-${String(rang)}`}>
                {ligne.map((valeur, colonne) => <Cellule key={String(colonne)} colonne={tableau.colonnes[colonne]}
                  valeur={valeur} />)}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      {decoupe.totalPages > 1 && <Pagination page={decoupe.page} totalPages={decoupe.totalPages} onChanger={setPage} />}
    </>
  );
}
