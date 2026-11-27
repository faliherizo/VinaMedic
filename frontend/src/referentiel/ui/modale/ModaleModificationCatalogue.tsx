import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useModifierCatalogue } from "../../application/cas-utilisation/useModifierCatalogue";
import type { Catalogue } from "../../domaine/modele/Catalogue";
import { libelleSaisi } from "../../domaine/regle/libelleSaisi";

interface Proprietes {
  readonly catalogue: Catalogue;
  readonly onFermer: () => void;
}

/** Modification des libellés d'un catalogue (MT-04 bis, CA-1, CA-2) : son code ne change pas ; se ferme une fois enregistrée. */
export function ModaleModificationCatalogue({ catalogue, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const modification = useModifierCatalogue(catalogue.id);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    modification.mutate({ francais: valeurDuChamp(donnees, "libelles"), anglais: valeurDuChamp(donnees, "libelleAnglais") },
      { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("referentiel.catalogues.modification.titre", { code: catalogue.code })} onFermer={onFermer}>
      <p>{t("referentiel.catalogues.modification.explication", { code: catalogue.code })}</p>
      {modification.isError && <AlerteErreur erreur={modification.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("referentiel.champ.libelleFrancais")} nom="libelles" erreur={modification.error}
          valeurInitiale={libelleSaisi(catalogue.libelles, "fr-CA")} />
        <ChampFormulaire libelle={t("referentiel.champ.libelleAnglais")} nom="libelleAnglais" erreur={modification.error}
          valeurInitiale={libelleSaisi(catalogue.libelles, "en-CA")} />
        <button type="submit" disabled={modification.isPending}>{t("referentiel.catalogues.modification.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
