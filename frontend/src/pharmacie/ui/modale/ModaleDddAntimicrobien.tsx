import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { Antimicrobien, DddSaisie } from "../../domaine/modele/Antimicrobien";
import { enMajuscules } from "../../domaine/regle/saisie";
import { ValeurDdd } from "../composant/ValeurDdd";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly onFermer: () => void;
}

/** Historique des DDD et ajout d'une DDD datée (VM-01, CA-3 ; EF-19) : une révision n'efface jamais la valeur précédente. */
export function ModaleDddAntimicrobien({ antimicrobien, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const definition = useEcrireAntimicrobien((gateway, ddd: DddSaisie) => gateway.definirDdd(antimicrobien.id, ddd));
  const historique = antimicrobien.historiqueDdd;
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    definition.mutate({ voie: enMajuscules(valeurDuChamp(donnees, "voie")), quantite: valeurDuChamp(donnees, "quantite"),
      unite: valeurDuChamp(donnees, "unite").trim(), effetDu: valeurDuChamp(donnees, "effetDu") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("pharmacie.dddModale.titre", { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t("pharmacie.dddModale.explication")}</p>
      <h3>{t("pharmacie.dddModale.historique")}</h3>
      {historique.length === 0 ? <p>{t("pharmacie.dddModale.aucune")}</p> : (
        <ul>{historique.map((ddd) => <li key={`${ddd.voie}-${ddd.effetDu}`}><ValeurDdd ddd={ddd} estDatee /></li>)}</ul>
      )}
      {definition.isError && <AlerteErreur erreur={definition.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("pharmacie.champ.voie")} aide={t("pharmacie.champ.aideVoie")} nom="voie" erreur={definition.error} />
        <ChampFormulaire libelle={t("pharmacie.champ.quantite")} nom="quantite" erreur={definition.error} />
        <ChampFormulaire libelle={t("pharmacie.champ.unite")} aide={t("pharmacie.champ.aideUnite")} nom="unite" erreur={definition.error} />
        <ChampFormulaire libelle={t("pharmacie.champ.effetDu")} nom="effetDu" type="date" erreur={definition.error} />
        <button type="submit" disabled={definition.isPending}>{t("pharmacie.dddModale.ajouter")}</button>
      </form>
    </ModaleDialogue>
  );
}
