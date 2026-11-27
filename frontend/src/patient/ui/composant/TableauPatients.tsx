import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { PatientResume } from "../../domaine/modele/Patient";

interface Proprietes {
  readonly patients: readonly PatientResume[];
  /** Légende du tableau ; par défaut, celle des résultats de la recherche par nom. */
  readonly legende?: string;
}

/** Résultats de recherche (UI-31) : tableau natif, en-têtes de colonne, lien vers la fiche. */
export function TableauPatients({ patients, legende }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{legende ?? t("patient.recherche.resultats")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("patient.colonne.nom")}</th>
          <th scope="col">{t("patient.colonne.prenom")}</th>
          <th scope="col">{t("patient.colonne.dateNaissance")}</th>
          <th scope="col">{t("patient.colonne.etat")}</th>
        </tr>
      </thead>
      <tbody>
        {patients.map((patient) => (
          <tr key={patient.id}>
            <td>
              <Link to={`/patients/${patient.id}`}>{patient.nom}</Link>
            </td>
            <td>{patient.prenom}</td>
            <td>{patient.dateNaissance}</td>
            <td>{t(`patient.etat.${patient.etatIdentite}`)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
