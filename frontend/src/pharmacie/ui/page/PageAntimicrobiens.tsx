import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAntimicrobiens } from "../../application/cas-utilisation/useAntimicrobiens";
import type { Antimicrobien } from "../../domaine/modele/Antimicrobien";
import { type ActionAntimicrobien, TableauAntimicrobiens } from "../composant/TableauAntimicrobiens";
import { ModaleDddAntimicrobien } from "../modale/ModaleDddAntimicrobien";
import { ModaleModificationAntimicrobien } from "../modale/ModaleModificationAntimicrobien";
import { ModaleNouvelAntimicrobien } from "../modale/ModaleNouvelAntimicrobien";
import { ModaleSurveillanceAntimicrobien } from "../modale/ModaleSurveillanceAntimicrobien";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: ActionAntimicrobien; readonly antimicrobien: Antimicrobien };

interface ProprietesModale {
  readonly modale: Modale;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois. */
function ModaleCourante({ modale, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "creation":
      return <ModaleNouvelAntimicrobien onFermer={onFermer} />;
    case "modification":
      return <ModaleModificationAntimicrobien antimicrobien={modale.antimicrobien} onFermer={onFermer} />;
    case "ddd":
      return <ModaleDddAntimicrobien antimicrobien={modale.antimicrobien} onFermer={onFermer} />;
    case "surveillance":
      return <ModaleSurveillanceAntimicrobien antimicrobien={modale.antimicrobien} onFermer={onFermer} />;
  }
}

/** États de la liste paginée côté serveur : chargement, erreur annoncée, liste vide, antimicrobiens. */
function ListeAntimicrobiens({ onOuvrir }: { readonly onOuvrir: (modale: Modale) => void }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const antimicrobiens = useAntimicrobiens(page);
  if (antimicrobiens.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (antimicrobiens.isError) return <AlerteErreur erreur={antimicrobiens.error} />;
  if (antimicrobiens.data.elements.length === 0) return <p>{t("pharmacie.aucun")}</p>;
  return (
    <>
      <TableauAntimicrobiens antimicrobiens={antimicrobiens.data.elements}
        onAction={(antimicrobien, nature) => onOuvrir({ nature, antimicrobien })} />
      <Pagination page={antimicrobiens.data.page} totalPages={antimicrobiens.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Référentiel des antimicrobiens du tenant (VM-01) : molécules, classe ATC, DDD datées par voie, sélection sous surveillance. */
export function PageAntimicrobiens() {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("pharmacie.titre")}</h1>
      <p>{t("pharmacie.explication")}</p>
      <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("pharmacie.nouveau")}</button>
      <ListeAntimicrobiens onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
