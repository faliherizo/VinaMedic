import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import {
  useDesignerParametresPharmacie, useRechargerParametresPharmacie,
} from "../../application/cas-utilisation/useParametresPharmacie";
import type { ParametresPharmacie } from "../../domaine/modele/Antimicrobien";
import { RappelVersionCourante } from "../composant/RappelVersionCourante";

interface Proprietes {
  readonly parametres: ParametresPharmacie;
  readonly onFermer: () => void;
}

/** Code du catalogue désigné, ou « Aucun ». */
function codeDesigne(parametres: ParametresPharmacie, id: string | null, aucun: string): string {
  return parametres.catalogues.find((catalogue) => catalogue.id === id)?.code ?? aucun;
}

/** Désignation de la version courante rechargée, nommée par les codes des catalogues. */
function designesDe(rappel: ParametresPharmacie, aucun: string): { readonly voies: string; readonly unites: string } {
  return { voies: codeDesigne(rappel, rappel.catalogueVoiesId, aucun), unites: codeDesigne(rappel, rappel.catalogueUnitesId, aucun) };
}

/**
 * Le tenant désigne les catalogues de voies et d'unités dont les DDD prennent leurs valeurs (VM-01, ADR 0041), sur la version lue
 * (ADR 0040) : une désignation concurrente est nommée par l'alerte commune, la version courante se recharge sans perdre la saisie.
 */
export function ModaleParametresPharmacie({ parametres, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const designation = useDesignerParametresPharmacie();
  const rechargement = useRechargerParametresPharmacie();
  const [version, setVersion] = useState(parametres.version);
  const [rappel, setRappel] = useState<ParametresPharmacie | null>(null);
  const conflit = designation.error instanceof ErreurApi ? designation.error.conflit : null;
  const options = parametres.catalogues.map((catalogue) => ({
    valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
  }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const catalogue = (nom: string) => valeurDuChamp(donnees, nom) || null;
    setRappel(null);
    designation.mutate({ designation: { catalogueVoiesId: catalogue("catalogueVoiesId"),
      catalogueUnitesId: catalogue("catalogueUnitesId") }, version }, { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); setRappel(relus); designation.reset(); } });
  };
  const aucun = t("pharmacie.parametres.aucun");
  return (
    <ModaleDialogue titre={t("pharmacie.parametres.modification")} onFermer={onFermer}>
      <p>{t("pharmacie.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {designation.isError && conflit === null && <AlerteErreur erreur={designation.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelVersionCourante texte={rappel === null ? null : t("pharmacie.parametres.versionCourante", designesDe(rappel, aucun))} />
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("pharmacie.parametres.voies")} nom="catalogueVoiesId" options={options}
          optionVide={aucun} valeurInitiale={parametres.catalogueVoiesId ?? ""} erreur={designation.error} />
        <ChampSelection libelle={t("pharmacie.parametres.unites")} nom="catalogueUnitesId" options={options}
          optionVide={aucun} valeurInitiale={parametres.catalogueUnitesId ?? ""} erreur={designation.error} />
        <button type="submit" disabled={designation.isPending}>{t("pharmacie.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
