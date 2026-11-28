import { useId } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { AntibiogrammeCumule, AntimicrobienCumule } from "../../domaine/modele/AntibiogrammeCumule";
import { formaterDate, formaterPourcentage, lignesCumulees, type ContenuCase } from "../../domaine/regle/grilleCumulee";

/**
 * Une région qui défile doit recevoir le focus pour que le clavier la fasse défiler (2.1.1, règle axe « scrollable-region-focusable ») ;
 * elle est nommée par la légende du tableau. La page, elle, ne défile jamais latéralement.
 */
const REGION_DEFILANTE_FOCALISABLE = 0;

function EnteteAntimicrobien({ antimicrobien }: { readonly antimicrobien: AntimicrobienCumule }) {
  const { t, i18n } = useTranslation();
  const libelle = libelleTraduit(antimicrobien.libelles, i18n.language, antimicrobien.code);
  return (
    <th scope="col">
      <abbr title={libelle}>{antimicrobien.abreviation ?? antimicrobien.code}</abbr>
      <span className="libelle-complet">{libelle}</span>
      {antimicrobien.classeAtc !== null && (
        <span className="libelle-complet">{t("microbiologie.cumul.classe", { classe: antimicrobien.classeAtc })}</span>
      )}
    </th>
  );
}

/**
 * Case du tableau : % S suivi du nombre d'isolats testés ; sous le seuil, la mention « Moins de N isolats » remplace le pourcentage
 * (R-8) ; une molécule non testée est dite telle. Toujours un texte, jamais la seule couleur (1.4.1).
 */
function CelluleCumulee({ contenu, seuil }: { readonly contenu: ContenuCase; readonly seuil: number }) {
  const { t, i18n } = useTranslation();
  if (contenu.nature === "nonTestee") return <td>{t("microbiologie.nonTeste")}</td>;
  const testes = <span className="detail-mesure">{t("microbiologie.cumul.testes", { count: contenu.testes })}</span>;
  if (contenu.nature === "sousSeuil") {
    return <td className="case-masquee"><span className="mention-seuil">{t("microbiologie.cumul.sousSeuil", { count: seuil })}</span>{testes}</td>;
  }
  return (
    <td>
      <span className="pourcentage-sensible">
        {t("microbiologie.cumul.pourcentage", { pourcentage: formaterPourcentage(contenu.pourcentage, i18n.language) })}
      </span>
      {testes}
    </td>
  );
}

/** Organisme (lignes, premiers isolats décroissants) × antibiotique (colonnes, par classe ATC) : % S des premiers isolats. */
export function TableauAntibiogrammeCumule({ cumul }: { readonly cumul: AntibiogrammeCumule }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  const periode = { du: formaterDate(cumul.du, i18n.language), au: formaterDate(cumul.au, i18n.language) };
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-antibiogramme tableau-cumule">
        <caption id={titre}>{t("microbiologie.cumul.tableau", periode)}</caption>
        <thead>
          <tr>
            <th scope="col">{t("microbiologie.cumul.organisme")}</th>
            {cumul.antimicrobiens.map((antimicrobien) => <EnteteAntimicrobien key={antimicrobien.code} antimicrobien={antimicrobien} />)}
          </tr>
        </thead>
        <tbody>
          {lignesCumulees(cumul).map((ligne) => (
            <tr key={ligne.organisme.id}>
              <th scope="row">
                <span className="ligne-entete">
                  {libelleTraduit(ligne.organisme.libelles, i18n.language, ligne.organisme.code ?? t("microbiologie.organismeRetire"))}
                </span>
                <span className="ligne-entete detail-entete">{t("microbiologie.cumul.premiersIsolats", { count: ligne.organisme.isolats })}</span>
              </th>
              {ligne.cellules.map((cellule) => (
                <CelluleCumulee key={cellule.antimicrobien} contenu={cellule.contenu} seuil={cumul.seuilMinimal} />
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
