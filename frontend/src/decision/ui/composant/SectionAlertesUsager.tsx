import { useId } from "react";
import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useAlertes, usePriorites } from "../../application/cas-utilisation/useAlertes";
import type { Alerte, FiltresAlertes, Priorite } from "../../domaine/modele/Decision";
import { AUCUN_FILTRE, ETATS_OUVERTS, libellePriorite } from "../../domaine/regle/alertes";
import { EtatDeLAlerte, RegleDeLAlerte } from "./TableauAlertes";

/** Première page seulement : la fiche résume, la liste complète s'ouvre par le lien. */
const PREMIERE_PAGE = 1;

/** Tabulation : la région défilante reçoit le focus pour défiler au clavier (WCAG 2.1.1). */
const REGION_DEFILANTE_FOCALISABLE = 0;

function TableauAlertesUsager({ alertes, priorites }: { readonly alertes: readonly Alerte[]; readonly priorites: readonly Priorite[] }) {
  const { t, i18n } = useTranslation();
  const titre = useId();
  return (
    <div className="defilement-horizontal" role="region" aria-labelledby={titre} tabIndex={REGION_DEFILANTE_FOCALISABLE}>
      <table className="tableau-alertes">
        <caption id={titre}>{t("decision.alertesUsager.tableau")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("decision.alertes.priorite")}</th><th scope="col">{t("decision.alertes.regle")}</th>
            <th scope="col">{t("decision.alertes.motif")}</th><th scope="col">{t("decision.alertes.etat")}</th>
          </tr>
        </thead>
        <tbody>
          {alertes.map((alerte) => (
            <tr key={alerte.id}>
              <td>{t("decision.alertes.rang", { rang: alerte.priorite.rang,
                libelle: libellePriorite(alerte.priorite, priorites, i18n.language) })}</td>
              <td><RegleDeLAlerte alerte={alerte} /></td>
              <td>{t(alerte.motif.code, alerte.motif.arguments)}</td>
              <td><EtatDeLAlerte alerte={alerte} /></td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Message de la région d'état : chargement, aucune alerte ouverte, ou leur nombre ; rien sur une erreur (annoncée à part). */
function statut(alertes: ReturnType<typeof useAlertes>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (alertes.isPending) return t("commun.chargement");
  if (alertes.isError) return "";
  if (alertes.data.total === 0) return t("decision.alertesUsager.aucune");
  return t("decision.alertesUsager.nombre", { count: alertes.data.total });
}

/**
 * Alertes ouvertes de l'usager sur sa fiche (VM-27, EF-11, maquette 05) : nouvelles, vues ou reportées, priorité, règle, motif et
 * état ; le lien ouvre la liste des alertes filtrée sur cet usager. L'usager est désigné par l'identifiant interne de l'adresse,
 * jamais par un identifiant nominatif (règle 11).
 */
export function SectionAlertesUsager() {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const filtres: FiltresAlertes = { ...AUCUN_FILTRE, patientId: id, etats: ETATS_OUVERTS };
  const alertes = useAlertes(filtres, PREMIERE_PAGE);
  const priorites = usePriorites();
  return (
    <section aria-labelledby="titre-alertes-usager">
      <h2 id="titre-alertes-usager">{t("decision.alertesUsager.titre")}</h2>
      <p role="status">{statut(alertes, t)}</p>
      {alertes.isError && <AlerteErreur erreur={alertes.error} />}
      {alertes.isSuccess && alertes.data.total > 0 && <TableauAlertesUsager alertes={alertes.data.elements} priorites={priorites.data ?? []} />}
      <p><Link to={`/antibiogouvernance/alertes?${new URLSearchParams({ patientId: id }).toString()}`}>
        {t("decision.alertesUsager.lien")}</Link></p>
    </section>
  );
}
