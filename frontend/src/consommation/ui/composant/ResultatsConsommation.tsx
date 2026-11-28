import type { UseQueryResult } from "@tanstack/react-query";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import type { Consommation } from "../../domaine/modele/Consommation";
import { estSansConsommation } from "../../domaine/regle/resultat";
import { AvertissementNonCalculables } from "./AvertissementNonCalculables";
import { TableauConsommation } from "./TableauConsommation";

interface Proprietes {
  readonly requete: UseQueryResult<Consommation>;
  readonly onChangerPage: (page: number) => void;
}

/** États du calcul : chargement, erreur annoncée, aucune consommation, tableau (non calculables en tête) et pagination des lignes. */
export function ResultatsConsommation({ requete, onChangerPage }: Proprietes) {
  const { t } = useTranslation();
  if (requete.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (requete.isError) return <AlerteErreur erreur={requete.error} />;
  const consommation = requete.data;
  if (estSansConsommation(consommation)) return <p>{t("consommation.aucune")}</p>;
  const { lignes } = consommation;
  return (
    <section aria-labelledby="titre-resultats-consommation">
      <h2 id="titre-resultats-consommation">{t("consommation.resultats")}</h2>
      {consommation.nonCalculables.length > 0 && <AvertissementNonCalculables nonCalculables={consommation.nonCalculables} />}
      <TableauConsommation consommation={consommation} />
      {consommation.regrouperPar.some((axe) => axe === "UNITE" || axe === "INSTALLATION")
        && <p className="note-attribution">{t("consommation.noteAttribution")}</p>}
      {lignes.totalPages > 1 && <Pagination page={lignes.page} totalPages={lignes.totalPages} onChanger={onChangerPage} />}
    </section>
  );
}
