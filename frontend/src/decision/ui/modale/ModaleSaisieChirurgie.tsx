import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireProphylaxie, useTypesChirurgie } from "../../application/cas-utilisation/useProphylaxie";

interface Proprietes {
  readonly patient: string;
  readonly onFermer: () => void;
}

/**
 * Saisie d'un cas chirurgical (EF-28, ADR 0051), en modale native : type de la liste du tenant, heures locales d'incision et de fin ;
 * chaque erreur renvoyée par le serveur est affichée sous son champ. L'usager est ensuite réévalué par le dépistage.
 */
export function ModaleSaisieChirurgie({ patient, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const types = useTypesChirurgie();
  const saisie = useEcrireProphylaxie((gateway, formulaire: FormData) => gateway.saisirChirurgie({ patientId: patient,
    typeChirurgie: valeurDuChamp(formulaire, "typeChirurgie"), incisionLe: valeurDuChamp(formulaire, "incisionLe"),
    finLe: valeurDuChamp(formulaire, "finLe") }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    saisie.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const options = (types.data ?? []).map((type) => ({ valeur: type.code, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  return (
    <ModaleDialogue titre={t("decision.prophylaxie.saisie.titre")} onFermer={onFermer}>
      <p>{t("decision.prophylaxie.saisie.explication")}</p>
      {types.isError && <AlerteErreur erreur={types.error} />}
      {saisie.isError && <AlerteErreur erreur={saisie.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("decision.prophylaxie.saisie.type")} nom="typeChirurgie" options={options} erreur={saisie.error}
          optionVide={t("decision.prophylaxie.saisie.choisirType")} />
        <ChampFormulaire libelle={t("decision.prophylaxie.saisie.incision")} nom="incisionLe" type="datetime-local" erreur={saisie.error} />
        <ChampFormulaire libelle={t("decision.prophylaxie.saisie.fin")} nom="finLe" type="datetime-local" erreur={saisie.error} />
        <button type="submit" disabled={saisie.isPending}>{t("decision.prophylaxie.saisie.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
