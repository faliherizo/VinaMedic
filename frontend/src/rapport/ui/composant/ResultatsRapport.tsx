import type { UseQueryResult } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerFichier } from "../../../commun/ui/composant/useEnregistrerFichier";
import { useExporterRapport } from "../../application/cas-utilisation/useRapports";
import { FORMATS_EXPORT, type SourceExport, type TableauRapport } from "../../domaine/modele/Rapport";
import { GraphiqueRapport } from "./GraphiqueRapport";
import { SynthesesRapport } from "./SynthesesRapport";
import { TableauResultats } from "./TableauResultats";

interface Proprietes {
  readonly requete: UseQueryResult<TableauRapport>;
  /** Ce que l'export reproduit (EF-06) : les critères du rapport ad hoc, ou le modèle exécuté. */
  readonly source: SourceExport;
}

/** Exports du rapport affiché : un bouton par format, le fichier enregistré sous le nom proposé par le serveur. */
function Exports({ source }: { readonly source: SourceExport }) {
  const { t } = useTranslation();
  const exportation = useExporterRapport();
  const enregistrer = useEnregistrerFichier();
  return (
    <section aria-labelledby="exports-rapport-titre">
      <h3 id="exports-rapport-titre">{t("rapport.exports.titre")}</h3>
      {exportation.isError && <AlerteErreur erreur={exportation.error} />}
      <div className="actions">
        {FORMATS_EXPORT.map((format) => (
          <button key={format} type="button" disabled={exportation.isPending}
            onClick={() => { exportation.mutate({ source, format }, { onSuccess: enregistrer }); }}>
            {t(`rapport.exports.${format}`)}
          </button>
        ))}
      </div>
    </section>
  );
}

/** Rapport produit en temps réel (EF-05) : nombre de lignes annoncé, graphique, tableau paginé et exports. */
export function ResultatsRapport({ requete, source }: Proprietes) {
  const { t } = useTranslation();
  return (
    <section aria-labelledby="resultats-rapport-titre">
      <h2 id="resultats-rapport-titre">{t("rapport.resultats.titre")}</h2>
      <p role="status">{requete.isPending ? t("commun.chargement")
        : t("rapport.resultats.nombre", { count: requete.data?.lignes.length ?? 0 })}</p>
      {requete.isError && <AlerteErreur erreur={requete.error} />}
      {requete.isSuccess && <SynthesesRapport syntheses={requete.data.syntheses} />}
      {requete.isSuccess && requete.data.lignes.length > 0 && (
        <>
          <GraphiqueRapport tableau={requete.data} />
          <TableauResultats tableau={requete.data} />
          <Exports source={source} />
        </>
      )}
    </section>
  );
}
