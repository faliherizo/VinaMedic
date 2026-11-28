import { useEffect, useId, useRef, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDefinirParametresCumul, useRechargerParametresCumul } from "../../application/cas-utilisation/useParametresCumul";
import type { ParametresCumul } from "../../domaine/modele/AntibiogrammeCumule";

const SEUIL = "seuilMinimal";
const DEPISTAGE = "specimensDepistage";

interface Proprietes {
  readonly parametres: ParametresCumul;
  readonly onFermer: () => void;
}

/** Types de spécimen de dépistage : cases à cocher parmi le catalogue des spécimens ; l'erreur de l'API est reliée au groupe. */
function SpecimensDepistage({ parametres, erreur }: { readonly parametres: ParametresCumul; readonly erreur: unknown }) {
  const { t, i18n } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp(DEPISTAGE) : undefined;
  return (
    <fieldset className="champ-formulaire" aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`}>
      <legend>{t("microbiologie.cumul.parametres.depistage")}</legend>
      <p id={`${id}-aide`}>{t("microbiologie.cumul.parametres.aideDepistage")}</p>
      {code !== undefined && (
        <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`, { defaultValue: t("commun.erreur.commun.validation.invalide") })}</p>
      )}
      {parametres.specimens.length === 0 ? <p>{t("microbiologie.cumul.parametres.aucunSpecimen")}</p> : (
        <div className="cases-filtre">
          {parametres.specimens.map((specimen) => (
            <label key={specimen.id} className="case">
              <input type="checkbox" name={DEPISTAGE} value={specimen.id} defaultChecked={parametres.specimensDepistage.includes(specimen.id)} />
              {libelleTraduit(specimen.libelles, i18n.language, specimen.code)}
            </label>
          ))}
        </div>
      )}
    </fieldset>
  );
}

/**
 * Rappel de la version courante rechargée (EF-03, ADR 0040). La région `status` existe dès l'ouverture pour que le texte injecté soit
 * annoncé ; il reçoit le focus à son apparition, le bouton qui l'avait disparaissant avec l'alerte (2.4.3).
 */
function RappelVersion({ texte }: { readonly texte: string | null }) {
  const { t } = useTranslation();
  const zone = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (texte !== null) zone.current?.focus();
  }, [texte]);
  return (
    <div role="status">
      {texte !== null && (
        <div ref={zone} tabIndex={-1}>
          <p>{t("commun.conflit.recharge")}</p>
          <p>{texte}</p>
        </div>
      )}
    </div>
  );
}

/**
 * Paramètres de l'antibiogramme cumulé (R-3, R-8) écrits sur la version lue (ADR 0040) : une écriture concurrente nomme son auteur,
 * la version courante se recharge sans effacer la saisie ; un refus nomme le champ à corriger.
 */
export function ModaleParametresCumul({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useDefinirParametresCumul();
  const rechargement = useRechargerParametresCumul();
  const [version, setVersion] = useState(parametres.version);
  const [rappel, setRappel] = useState<ParametresCumul | null>(null);
  const conflit = definition.error instanceof ErreurApi ? definition.error.conflit : null;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    setRappel(null);
    definition.mutate({ definition: { seuilMinimal: Number(valeurDuChamp(donnees, SEUIL)),
      specimensDepistage: donnees.getAll(DEPISTAGE).filter((valeur): valeur is string => typeof valeur === "string") }, version },
    { onSuccess: onFermer });
  };
  const recharger = () => {
    rechargement.mutate(undefined, { onSuccess: (relus) => { setVersion(relus.version); setRappel(relus); definition.reset(); } });
  };
  return (
    <ModaleDialogue titre={t("microbiologie.cumul.parametres.titre")} onFermer={onFermer}>
      <p>{t("microbiologie.cumul.parametres.explication")}</p>
      {conflit !== null && <AlerteConflitVersion conflit={conflit} enRechargement={rechargement.isPending} onRecharger={recharger} />}
      {definition.isError && conflit === null && <AlerteErreur erreur={definition.error} />}
      {rechargement.isError && <AlerteErreur erreur={rechargement.error} />}
      <RappelVersion texte={rappel === null ? null : t("microbiologie.cumul.parametres.versionCourante",
        { seuil: rappel.seuilMinimal, count: rappel.specimensDepistage.length })} />
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("microbiologie.cumul.parametres.seuil")} nom={SEUIL} type="number" erreur={definition.error}
          aide={t("microbiologie.cumul.parametres.aideSeuil")} valeurInitiale={String(parametres.seuilMinimal)} />
        <SpecimensDepistage parametres={parametres} erreur={definition.error} />
        <button type="submit" disabled={definition.isPending}>{t("microbiologie.cumul.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
