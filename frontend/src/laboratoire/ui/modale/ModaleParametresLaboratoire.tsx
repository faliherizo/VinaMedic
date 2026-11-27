import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDesignerParametresLaboratoire } from "../../application/cas-utilisation/useParametresLaboratoire";
import type { ParametresLaboratoire } from "../../domaine/modele/Laboratoire";
import { ecrireCodesObservation, lireCodesObservation } from "../../domaine/regle/codesObservation";
import { ChampCodesObservation } from "../composant/ChampCodesObservation";

interface Proprietes {
  readonly parametres: ParametresLaboratoire;
  readonly onFermer: () => void;
}

/** Le tenant désigne ses catalogues de laboratoire et ses codes d'observation d'organisme (ST-01 bis, CA-6). */
export function ModaleParametresLaboratoire({ parametres, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const designation = useDesignerParametresLaboratoire();
  const options = parametres.catalogues.map((catalogue) => ({
    valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
  }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const catalogue = (nom: string) => valeurDuChamp(donnees, nom) || null;
    designation.mutate({ catalogueSpecimensId: catalogue("catalogueSpecimensId"),
      catalogueOrganismesId: catalogue("catalogueOrganismesId"),
      codesObservationOrganisme: lireCodesObservation(valeurDuChamp(donnees, "codesObservationOrganisme")) },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("laboratoire.parametres.modification")} onFermer={onFermer}>
      <p>{t("laboratoire.parametres.explication")}</p>
      {designation.isError && <AlerteErreur erreur={designation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("laboratoire.champ.specimens")} nom="catalogueSpecimensId" options={options}
          optionVide={t("laboratoire.aucun")} valeurInitiale={parametres.catalogueSpecimensId ?? ""} erreur={designation.error} />
        <ChampSelection libelle={t("laboratoire.champ.organismes")} nom="catalogueOrganismesId" options={options}
          optionVide={t("laboratoire.aucun")} valeurInitiale={parametres.catalogueOrganismesId ?? ""} erreur={designation.error} />
        <ChampCodesObservation libelle={t("laboratoire.champ.codes")} aide={t("laboratoire.parametres.aideCodes")}
          nom="codesObservationOrganisme" valeurInitiale={ecrireCodesObservation(parametres.codesObservationOrganisme)}
          erreur={designation.error} />
        <button type="submit" disabled={designation.isPending}>{t("laboratoire.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
