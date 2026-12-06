import { useTranslation } from "react-i18next";
import type { EntreeJournalAcces } from "../../domaine/modele/JournalAcces";
import { resultatAcces } from "../../domaine/regle/resultatAcces";

interface Proprietes {
  readonly entrees: readonly EntreeJournalAcces[];
  readonly onDetail: (entree: EntreeJournalAcces) => void;
}

const COLONNES = ["rang", "moment", "natureColonne", "resultat", "sujet", "origine", "actions"] as const;

/** Entrées du journal des accès, de la plus récente à la plus ancienne : rang, moment, nature, résultat écrit, sujet, origine. */
export function TableauJournalAcces({ entrees, onDetail }: Proprietes) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "medium" });
  const inconnu = t("identite.journalAcces.inconnu");
  const nature = (entree: EntreeJournalAcces) => t(`identite.journalAcces.nature.${entree.nature}`, { defaultValue: entree.nature });
  const libelleDetail = (entree: EntreeJournalAcces) => (entree.chainage === null
    ? t("identite.journalAcces.voirDetail", { nature: nature(entree), moment: moment.format(new Date(entree.horodatage)) })
    : t("identite.journalAcces.voirDetailRang", { rang: entree.chainage.rang }));
  return (
    <table>
      <caption>{t("identite.journalAcces.tableau")}</caption>
      <thead>
        <tr>
          {COLONNES.map((colonne) => <th key={colonne} scope="col">{t(`identite.journalAcces.${colonne}`)}</th>)}
        </tr>
      </thead>
      <tbody>
        {entrees.map((entree, index) => (
          <tr key={entree.chainage?.rang ?? `hors-chaine-${String(index)}`}>
            <th scope="row">{entree.chainage?.rang ?? t("identite.journalAcces.horsChaine")}</th>
            <td>{moment.format(new Date(entree.horodatage))}</td>
            <td>{nature(entree)}</td>
            <td>{t(`identite.journalAcces.resultats.${resultatAcces(entree.nature)}`)}</td>
            <td>{entree.sujet === "" ? inconnu : entree.sujet}</td>
            <td>{entree.origine === "" ? inconnu : entree.origine}</td>
            <td>
              <button type="button" onClick={() => { onDetail(entree); }}>
                {libelleDetail(entree)}
              </button>
            </td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
