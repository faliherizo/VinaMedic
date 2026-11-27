import { useTranslation } from "react-i18next";
import type { LotMigration } from "../../domaine/modele/Integration";

/** Rapport de réconciliation d'un lot (ST-10, CA-1, UI-59) : volumes, taux de rejet, rejets par cause avec échantillons. */
export function RapportLot({ lot }: { readonly lot: LotMigration }) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="titre-rapport">
      <h2 id="titre-rapport">{t("integration.migration.rapport", { connecteur: lot.connecteur })}</h2>
      <dl>
        <div><dt>{t("integration.migration.lus")}</dt><dd>{lot.lus}</dd></div>
        <div><dt>{t("integration.migration.traites")}</dt><dd>{lot.traites}</dd></div>
        <div><dt>{t("integration.migration.sansEffet")}</dt><dd>{lot.sansEffet}</dd></div>
        <div><dt>{t("integration.migration.doublons")}</dt><dd>{lot.doublons}</dd></div>
        <div><dt>{t("integration.migration.rejetes")}</dt><dd>{lot.rejetes}</dd></div>
        <div><dt>{t("integration.migration.tauxRejet")}</dt><dd>{`${String(lot.tauxRejet)} %`}</dd></div>
      </dl>
      {lot.causes.length > 0 && (
        <table>
          <caption>{t("integration.migration.causes")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("integration.migration.cause")}</th>
              <th scope="col">{t("integration.migration.nombre")}</th>
              <th scope="col">{t("integration.migration.echantillons")}</th>
            </tr>
          </thead>
          <tbody>
            {lot.causes.map((cause) => (
              <tr key={cause.code}>
                <td>{t(`commun.erreur.${cause.code}`, { defaultValue: cause.code })}</td>
                <td>{cause.nombre}</td>
                <td>{cause.echantillons.join(", ")}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}
