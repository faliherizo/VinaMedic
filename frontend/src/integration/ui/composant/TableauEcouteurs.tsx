import { useTranslation } from "react-i18next";
import type { Ecouteur } from "../../domaine/modele/Integration";
import { cleChiffrement } from "../../domaine/regle/ecouteur";

/** Écouteurs MLLP des connecteurs (ST-15, règle 11) : lecture seule, l'exploitant les déclare dans la configuration de l'installation. */
export function TableauEcouteurs({ ecouteurs }: { readonly ecouteurs: readonly Ecouteur[] }) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  return (
    <table>
      <caption>{t("integration.ecouteurs.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("integration.ecouteurs.colonne.connecteur")}</th>
          <th scope="col">{t("integration.ecouteurs.colonne.port")}</th>
          <th scope="col">{t("integration.ecouteurs.colonne.chiffrement")}</th>
          <th scope="col">{t("integration.ecouteurs.colonne.etat")}</th>
          <th scope="col">{t("integration.ecouteurs.colonne.connexions")}</th>
          <th scope="col">{t("integration.ecouteurs.colonne.dernierMessage")}</th>
        </tr>
      </thead>
      <tbody>
        {ecouteurs.map((ecouteur) => (
          <tr key={`${ecouteur.connecteur}-${String(ecouteur.port)}`}>
            <th scope="row">{ecouteur.connecteur}</th>
            <td>{ecouteur.port}</td>
            <td>{t(cleChiffrement(ecouteur))}</td>
            <td>{t(ecouteur.estALEcoute ? "integration.ecouteurs.etat.aLEcoute" : "integration.ecouteurs.etat.arrete")}</td>
            <td>{ecouteur.connexionsActives}</td>
            <td>{ecouteur.dernierMessage === null ? t("integration.ecouteurs.jamais") : date.format(new Date(ecouteur.dernierMessage))}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
