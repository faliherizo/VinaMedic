import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";

/** Accès, depuis la fiche de l'usager, à ses interventions (VM-12) : la liste s'ouvre filtrée sur cet usager. */
export function LienInterventionsUsager() {
  const { t } = useTranslation();
  const { id } = useParams();
  if (id === undefined) return null;
  return (
    <section aria-labelledby="titre-interventions-usager">
      <h2 id="titre-interventions-usager">{t("intervention.usager.titre")}</h2>
      <p><Link to={`/antibiogouvernance/interventions?${new URLSearchParams({ patientId: id }).toString()}`}>
        {t("intervention.usager.lien")}</Link></p>
    </section>
  );
}
