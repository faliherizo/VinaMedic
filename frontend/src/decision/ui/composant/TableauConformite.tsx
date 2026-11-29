import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import type { ConformiteRegle } from "../../domaine/modele/Prophylaxie";
import { tauxLisible } from "../../domaine/regle/prophylaxie";

const COLONNES = ["jugees", "conformes", "nonConformes", "sansObjet"] as const;

/** Conformité par règle (EF-28) : comptes et taux écrits en texte, jamais signalés par la seule couleur (WCAG 1.4.1). */
export function TableauConformite({ regles }: { readonly regles: readonly ConformiteRegle[] }) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("decision.prophylaxie.conformite.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("decision.prophylaxie.conformite.regle")}</th>
          <th scope="col">{t("decision.prophylaxie.conformite.strategie")}</th>
          {COLONNES.map((colonne) => <th key={colonne} scope="col">{t(`decision.prophylaxie.conformite.${colonne}`)}</th>)}
          <th scope="col">{t("decision.prophylaxie.conformite.taux")}</th>
        </tr>
      </thead>
      <tbody>
        {regles.map((ligne) => (
          <tr key={ligne.regle.id}>
            <th scope="row">{libelleTraduit(ligne.regle.libelles, i18n.language, ligne.regle.code)}</th>
            <td>{t(`decision.strategie.${ligne.strategie}`)}</td>
            {COLONNES.map((colonne) => <td key={colonne}>{ligne[colonne]}</td>)}
            <td>{tauxLisible(ligne.tauxConformite, i18n.language)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
