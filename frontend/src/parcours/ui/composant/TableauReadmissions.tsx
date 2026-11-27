import { useTranslation } from "react-i18next";
import type { InstallationParcours, Readmission } from "../../domaine/modele/Parcours";

interface Proprietes {
  readonly readmissions: readonly Readmission[];
  readonly installations: readonly InstallationParcours[];
}

/** Détail des réadmissions (ST-18, règle 3) : séjour index, installation et date de réadmission, écart en jours ; rien de nominatif. */
export function TableauReadmissions({ readmissions, installations }: Proprietes) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium" });
  const installation = (id: string | null) => id === null ? t("parcours.readmissions.horsPortee")
    : installations.find((candidate) => candidate.id === id)?.code ?? id;
  return (
    <table>
      <caption>{t("parcours.readmissions.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("parcours.readmissions.colonne.visite")}</th>
          <th scope="col">{t("parcours.readmissions.colonne.sortie")}</th>
          <th scope="col">{t("parcours.readmissions.colonne.installation")}</th>
          <th scope="col">{t("parcours.readmissions.colonne.readmission")}</th>
          <th scope="col">{t("parcours.readmissions.colonne.ecart")}</th>
        </tr>
      </thead>
      <tbody>
        {readmissions.map((ligne) => (
          <tr key={ligne.sejourIndex}>
            <th scope="row">{ligne.visiteIndex}</th>
            <td>{date.format(new Date(ligne.sortiLe))}</td>
            <td>{installation(ligne.installationReadmission)}</td>
            <td>{date.format(new Date(ligne.readmisLe))}</td>
            <td>{t("parcours.readmissions.jours", { count: ligne.joursEcart })}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
