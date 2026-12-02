import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAntimicrobiens } from "../../application/cas-utilisation/useAntimicrobiens";
import { useParametresPharmacie } from "../../application/cas-utilisation/useParametresPharmacie";
import type { Antimicrobien, ChoixDose, ParametresPharmacie } from "../../domaine/modele/Antimicrobien";
import { SectionParametresPharmacie } from "../composant/SectionParametresPharmacie";
import { type ActionAntimicrobien, TableauAntimicrobiens } from "../composant/TableauAntimicrobiens";
import { ModaleDddAntimicrobien } from "../modale/ModaleDddAntimicrobien";
import { ModaleModificationAntimicrobien } from "../modale/ModaleModificationAntimicrobien";
import { ModaleNouvelAntimicrobien } from "../modale/ModaleNouvelAntimicrobien";
import { ModaleParametresPharmacie } from "../modale/ModaleParametresPharmacie";
import { ModaleRepriseAntimicrobien } from "../modale/ModaleRepriseAntimicrobien";
import { ModaleSurveillanceAntimicrobien } from "../modale/ModaleSurveillanceAntimicrobien";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "parametres"; readonly parametres: ParametresPharmacie }
  | { readonly nature: ActionAntimicrobien; readonly antimicrobien: Antimicrobien };

interface ProprietesModale {
  readonly modale: Modale;
  readonly choix: ChoixDose;
  readonly onFermer: () => void;
}

interface Proprietes {
  /** `pharmacie.administrer` : sans elle, l'écran est en lecture seule (le serveur refuse de toute façon). */
  readonly peutAdministrer: boolean;
  /** `pharmacie.reprendre` : annulation et correction motivées d'une saisie erronée (VM-01-R). */
  readonly peutReprendre: boolean;
}

const AUCUN_CHOIX: ChoixDose = { voies: [], unites: [] };

/** Une seule modale montée à la fois. */
function ModaleCourante({ modale, choix, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "creation":
      return <ModaleNouvelAntimicrobien onFermer={onFermer} />;
    case "parametres":
      return <ModaleParametresPharmacie parametres={modale.parametres} onFermer={onFermer} />;
    case "modification":
      return <ModaleModificationAntimicrobien antimicrobien={modale.antimicrobien} onFermer={onFermer} />;
    case "ddd":
      return <ModaleDddAntimicrobien antimicrobien={modale.antimicrobien} choix={choix} onFermer={onFermer} />;
    case "surveillance":
      return <ModaleSurveillanceAntimicrobien antimicrobien={modale.antimicrobien} onFermer={onFermer} />;
    case "reprise":
      return <ModaleRepriseAntimicrobien antimicrobien={modale.antimicrobien} choix={choix} onFermer={onFermer} />;
  }
}

/** États de la liste paginée côté serveur : chargement, erreur annoncée, liste vide, antimicrobiens. */
function ListeAntimicrobiens({ choix, peutAdministrer, peutReprendre, onOuvrir }: Proprietes & { readonly choix: ChoixDose;
  readonly onOuvrir: (modale: Modale) => void; }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const antimicrobiens = useAntimicrobiens(page);
  if (antimicrobiens.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (antimicrobiens.isError) return <AlerteErreur erreur={antimicrobiens.error} />;
  if (antimicrobiens.data.elements.length === 0) return <p>{t("pharmacie.aucun")}</p>;
  return (
    <>
      <TableauAntimicrobiens antimicrobiens={antimicrobiens.data.elements} choix={choix} peutAdministrer={peutAdministrer}
        peutReprendre={peutReprendre} onAction={(antimicrobien, nature) => onOuvrir({ nature, antimicrobien })} />
      <Pagination page={antimicrobiens.data.page} totalPages={antimicrobiens.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Référentiel des antimicrobiens du tenant (VM-01 ; reprise motivée, VM-01-R) : molécules, classe ATC, DDD datées par voie, sélection sous surveillance. */
export function PageAntimicrobiens({ peutAdministrer, peutReprendre }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  const parametres = useParametresPharmacie();
  const lus = parametres.data;
  return (
    <main>
      <h1>{t("pharmacie.titre")}</h1>
      <p>{t("pharmacie.explication")}</p>
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {lus !== undefined && (
        <SectionParametresPharmacie parametres={lus}
          {...(peutAdministrer ? { onModifier: () => setModale({ nature: "parametres", parametres: lus }) } : {})} />
      )}
      {peutAdministrer && <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("pharmacie.nouveau")}</button>}
      <ListeAntimicrobiens choix={lus ?? AUCUN_CHOIX} peutAdministrer={peutAdministrer} peutReprendre={peutReprendre}
        onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} choix={lus ?? AUCUN_CHOIX} onFermer={() => setModale(null)} />}
    </main>
  );
}
