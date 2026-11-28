import { useState } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useRegles } from "../../application/cas-utilisation/useRegles";
import type { RegleDepistage, VersionRegle } from "../../domaine/modele/Decision";
import { type ActionVersion, TableauVersions } from "../composant/TableauVersions";
import { ModaleDecisionVersion } from "../modale/ModaleDecisionVersion";
import { ModaleRedactionRegle } from "../modale/ModaleRedactionRegle";

interface Proprietes {
  /** `decision.regles.administrer` : rédiger des règles et des versions. */
  readonly peutAdministrer: boolean;
  /** `decision.regles.approuver` : approuver ou refuser un brouillon (quatre yeux). */
  readonly peutApprouver: boolean;
}

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "version"; readonly regle: RegleDepistage }
  | { readonly nature: ActionVersion; readonly regle: RegleDepistage; readonly version: VersionRegle };

function ModaleCourante({ modale, onFermer }: { readonly modale: Modale; readonly onFermer: () => void }) {
  switch (modale.nature) {
    case "creation":
      return <ModaleRedactionRegle onFermer={onFermer} />;
    case "version":
      return <ModaleRedactionRegle regle={modale.regle} onFermer={onFermer} />;
    default:
      return <ModaleDecisionVersion regle={modale.regle} version={modale.version} decision={modale.nature} onFermer={onFermer} />;
  }
}

/** États de la liste paginée des règles : chargement, erreur annoncée, aucune règle, règles et leurs versions. */
function ListeRegles({ peutAdministrer, peutApprouver, onOuvrir }: Proprietes & { readonly onOuvrir: (modale: Modale) => void }) {
  const { t, i18n } = useTranslation();
  const [page, setPage] = useState(1);
  const regles = useRegles(page);
  if (regles.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (regles.isError) return <AlerteErreur erreur={regles.error} />;
  if (regles.data.elements.length === 0) return <p>{t("decision.regles.aucune")}</p>;
  return (
    <>
      {regles.data.elements.map((regle) => (
        <section key={regle.id} aria-labelledby={`regle-${regle.id}`}>
          <h2 id={`regle-${regle.id}`}>{`${regle.code} — ${libelleTraduit(regle.libelles, i18n.language, regle.code)}`}</h2>
          {peutAdministrer && <button type="button" onClick={() => onOuvrir({ nature: "version", regle })}>
            {t("decision.regles.nouvelleVersion", { code: regle.code })}</button>}
          <TableauVersions regle={regle} peutApprouver={peutApprouver}
            onAction={(version, nature) => onOuvrir({ nature, regle, version })} />
        </section>
      ))}
      <Pagination page={regles.data.page} totalPages={regles.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Règles de dépistage du tenant (VM-10, EF-23) : versions datées, rédaction en brouillon, approbation par une autre personne. */
export function PageReglesDepistage({ peutAdministrer, peutApprouver }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("decision.regles.titre")}</h1>
      <p>{t("decision.regles.explication")}</p>
      {peutAdministrer && <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("decision.regles.nouvelle")}</button>}
      <ListeRegles peutAdministrer={peutAdministrer} peutApprouver={peutApprouver} onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
