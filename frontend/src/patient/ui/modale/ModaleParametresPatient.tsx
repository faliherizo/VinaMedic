import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDesignerPatient } from "../../application/cas-utilisation/useParametresPatient";
import type { ParametresPatient } from "../../domaine/modele/Patient";

interface Proprietes {
  readonly parametres: ParametresPatient;
  readonly onFermer: () => void;
}

/** Le tenant désigne son catalogue des sexes (ST-13 bis, règle 1) : aucune liste n'est figée. */
export function ModaleParametresPatient({ parametres, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const designation = useDesignerPatient();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    designation.mutate(valeurDuChamp(new FormData(evenement.currentTarget), "catalogueId") || null, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("patient.parametres.modification")} onFermer={onFermer}>
      {designation.isError && <AlerteErreur erreur={designation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("patient.parametres.catalogueSexes")} nom="catalogueId" optionVide={t("patient.parametres.aucun")}
          options={parametres.catalogues.map((catalogue) => ({
            valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
          }))}
          valeurInitiale={parametres.catalogueSexesId ?? ""} erreur={designation.error} />
        <button type="submit" disabled={designation.isPending}>{t("patient.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
