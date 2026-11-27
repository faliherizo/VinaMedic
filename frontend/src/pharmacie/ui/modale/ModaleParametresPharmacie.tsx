import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDesignerParametresPharmacie } from "../../application/cas-utilisation/useParametresPharmacie";
import type { ParametresPharmacie } from "../../domaine/modele/Antimicrobien";

interface Proprietes {
  readonly parametres: ParametresPharmacie;
  readonly onFermer: () => void;
}

/** Le tenant désigne les catalogues de voies et d'unités dont les DDD prennent leurs valeurs (VM-01, ADR 0041). */
export function ModaleParametresPharmacie({ parametres, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const designation = useDesignerParametresPharmacie();
  const options = parametres.catalogues.map((catalogue) => ({
    valeur: catalogue.id, libelle: `${catalogue.code} — ${libelleTraduit(catalogue.libelles, i18n.language, catalogue.code)}`,
  }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const catalogue = (nom: string) => valeurDuChamp(donnees, nom) || null;
    designation.mutate({ catalogueVoiesId: catalogue("catalogueVoiesId"), catalogueUnitesId: catalogue("catalogueUnitesId") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("pharmacie.parametres.modification")} onFermer={onFermer}>
      <p>{t("pharmacie.parametres.explication")}</p>
      {designation.isError && <AlerteErreur erreur={designation.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("pharmacie.parametres.voies")} nom="catalogueVoiesId" options={options}
          optionVide={t("pharmacie.parametres.aucun")} valeurInitiale={parametres.catalogueVoiesId ?? ""} erreur={designation.error} />
        <ChampSelection libelle={t("pharmacie.parametres.unites")} nom="catalogueUnitesId" options={options}
          optionVide={t("pharmacie.parametres.aucun")} valeurInitiale={parametres.catalogueUnitesId ?? ""} erreur={designation.error} />
        <button type="submit" disabled={designation.isPending}>{t("pharmacie.parametres.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
