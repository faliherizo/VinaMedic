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

interface ProprietesChamps {
  readonly parametres: ParametresPharmacie;
  readonly erreur: unknown;
}

/** Trois sélecteurs parmi les catalogues du tenant : voies et unités des DDD (VM-01), médicaments de la source (VM-04). */
function ChampsCatalogues({ parametres, erreur }: ProprietesChamps) {
  const { t, i18n } = useTranslation();
  const aucun = t("pharmacie.parametres.aucun");
  const options = parametres.catalogues.map((catalogue) => ({
    valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
  }));
  const champs = [
    ["catalogueVoiesId", "voies", parametres.catalogueVoiesId],
    ["catalogueUnitesId", "unites", parametres.catalogueUnitesId],
    ["catalogueMedicamentsId", "medicaments", parametres.catalogueMedicamentsId],
  ] as const;
  return champs.map(([nom, libelle, designe]) => (
    <ChampSelection key={nom} libelle={t(`pharmacie.parametres.${libelle}`)} nom={nom} options={options} optionVide={aucun}
      valeurInitiale={designe ?? ""} erreur={erreur} />
  ));
}

/**
 * Le tenant désigne les catalogues de voies et d'unités dont les DDD prennent leurs valeurs (VM-01, ADR 0041), sur la version lue
 * (ADR 0040) : une désignation concurrente est nommée par l'alerte commune, la version courante se recharge sans perdre la saisie.
 * Le catalogue des médicaments (VM-04, ADR 0042) se désigne au référentiel, seulement s'il a changé.
 */
export function ModaleParametresPharmacie({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const designation = useDesignerParametresPharmacie();
  const rechargement = useRechargerParametresPharmacie();
  const [version, setVersion] = useState(parametres.version);
  const [rappel, setRappel] = useState<ParametresPharmacie | null>(null);
  const conflit = designation.error instanceof ErreurApi ? designation.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const catalogue = (nom: string) => valeurDuChamp(donnees, nom) || null;
    const lu = (rappel ?? parametres).catalogueMedicamentsId;
    designation.mutate({ designation: { catalogueVoiesId: catalogue("catalogueVoiesId"),
      catalogueUnitesId: catalogue("catalogueUnitesId") }, version,
    medicaments: { lu, choisi: catalogue("catalogueMedicamentsId") } }, { onSuccess: onFermer });
    setRappel(null);
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); setRappel(relus); designation.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("pharmacie.parametres.modification")} onFermer={onFermer}>
      <p>{t("pharmacie.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {designation.isError && conflit === null && <AlerteErreur erreur={designation.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelVersionCourante texte={rappel === null ? null
        : t("pharmacie.parametres.versionCourante", designesDe(rappel, t("pharmacie.parametres.aucun")))} />
      <form onSubmit={soumettre} noValidate>
        <ChampsCatalogues parametres={parametres} erreur={designation.error} />
        <button type="submit" disabled={designation.isPending}>{t("pharmacie.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
