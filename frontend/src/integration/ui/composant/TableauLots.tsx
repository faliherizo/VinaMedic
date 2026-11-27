import { useTranslation } from "react-i18next";
import type { LotMigration } from "../../domaine/modele/Integration";

/** Historique des lots chargés (ST-10, UI-59), du plus récent au plus ancien. */
export function TableauLots({ lots }: { readonly lots: readonly LotMigration[] }) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" });
  return (
    <table>
      <caption>{t("integration.migration.historique")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("integration.migration.chargeLe")}</th>
          <th scope="col">{t("integration.migration.connecteur")}</th>
          <th scope="col">{t("integration.migration.lus")}</th>
          <th scope="col">{t("integration.migration.traites")}</th>
          <th scope="col">{t("integration.migration.doublons")}</th>
          <th scope="col">{t("integration.migration.rejetes")}</th>
          <th scope="col">{t("integration.migration.tauxRejet")}</th>
        </tr>
      </thead>
      <tbody>
        {lots.map((lot) => (
          <tr key={lot.id}>
            <td>{date.format(new Date(lot.chargeLe))}</td>
            <td>{lot.connecteur}</td>
            <td>{lot.lus}</td>
            <td>{lot.traites}</td>
            <td>{lot.doublons}</td>
            <td>{lot.rejetes}</td>
            <td>{`${String(lot.tauxRejet)} %`}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
