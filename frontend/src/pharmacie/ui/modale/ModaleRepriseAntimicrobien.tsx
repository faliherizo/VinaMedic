import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useEcrireAntimicrobien } from "../../application/cas-utilisation/useEcrireAntimicrobien";
import type { Antimicrobien, ChoixDose } from "../../domaine/modele/Antimicrobien";
import type { RepriseProposee, RepriseSaisie } from "../../domaine/modele/Reprise";
import { cleReprise, reprisesPossibles } from "../../domaine/regle/reprise";
import { DateLongue } from "../composant/DateLongue";
import { JournalReprises } from "../composant/JournalReprises";
import { ValeurDdd } from "../composant/ValeurDdd";

interface Proprietes {
  readonly antimicrobien: Antimicrobien;
  readonly choix: ChoixDose;
  readonly onFermer: () => void;
}

/** La reprise proposée en toutes lettres : « Annuler la DDD Intraveineuse : 14 g, à partir du 1 janvier 2030 ». */
function LibelleReprise({ proposee, choix }: { readonly proposee: RepriseProposee; readonly choix: ChoixDose }) {
  const { t } = useTranslation();
  const action = t(`pharmacie.repriseModale.proposition.${proposee.nature}`);
  if (proposee.nature === "ANNULATION_RETRAIT") return <>{action} <DateLongue iso={proposee.fin} /></>;
  return <>{action} <ValeurDdd ddd={proposee.ddd} choix={choix} estDatee /></>;
}

interface ProprietesFormulaire extends Proprietes {
  readonly proposee: RepriseProposee;
  readonly onRetour: () => void;
}

/** Motif exigé ; pour une correction, la quantité et l'unité corrigées (unité du catalogue désigné, comme à la définition). */
function FormulaireReprise({ antimicrobien, choix, proposee, onFermer, onRetour }: ProprietesFormulaire) {
  const { t, i18n } = useTranslation();
  const reprise = useEcrireAntimicrobien((gateway, saisie: RepriseSaisie) => gateway.reprendre(antimicrobien.id, saisie,
    antimicrobien.version));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    reprise.mutate({ proposee, motif: valeurDuChamp(donnees, "motif"), quantite: valeurDuChamp(donnees, "quantite"),
      unite: valeurDuChamp(donnees, "unite") }, { onSuccess: onFermer });
  };
  const unites = choix.unites.map((unite) => ({ valeur: unite.code, libelle: libelleTraduit(unite.libelles, i18n.language, unite.code) }));
  return (
    <>
      <p><LibelleReprise proposee={proposee} choix={choix} /></p>
      {reprise.isError && <AlerteErreur erreur={reprise.error} />}
      <form onSubmit={soumettre} noValidate>
        {proposee.nature === "CORRECTION_DDD" && (
          <>
            <ChampFormulaire libelle={t("pharmacie.champ.quantite")} nom="quantite" erreur={reprise.error}
              valeurInitiale={String(proposee.ddd.quantite)} />
            <ChampSelection libelle={t("pharmacie.champ.unite")} nom="unite" options={unites} erreur={reprise.error}
              valeurInitiale={proposee.ddd.unite} />
          </>
        )}
        <ChampFormulaire libelle={t("pharmacie.champ.motif")} aide={t("pharmacie.champ.aideMotif")} nom="motif" erreur={reprise.error} />
        <div className="actions">
          <button type="submit" disabled={reprise.isPending}>{t(`pharmacie.repriseModale.confirmer.${proposee.nature}`)}</button>
          <button type="button" onClick={onRetour}>{t("pharmacie.repriseModale.retour")}</button>
        </div>
      </form>
    </>
  );
}

/**
 * Reprise motivée d'une saisie erronée (VM-01-R, ADR 0057) : seules les reprises que l'état de l'antimicrobien permet sont
 * proposées ; la reprise choisie demande un motif ; le journal des reprises suit.
 */
export function ModaleRepriseAntimicrobien({ antimicrobien, choix, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [choisie, setChoisie] = useState<RepriseProposee | null>(null);
  const proposees = reprisesPossibles(antimicrobien);
  return (
    <ModaleDialogue titre={t("pharmacie.repriseModale.titre", { code: antimicrobien.code })} onFermer={onFermer}>
      <p>{t("pharmacie.repriseModale.explication")}</p>
      {choisie !== null ? (
        <FormulaireReprise antimicrobien={antimicrobien} choix={choix} proposee={choisie} onFermer={onFermer}
          onRetour={() => setChoisie(null)} />
      ) : proposees.length === 0 ? <p>{t("pharmacie.repriseModale.aucune")}</p> : (
        <ul className="liste-actions">
          {proposees.map((proposee) => (
            <li key={cleReprise(proposee)}>
              <button type="button" onClick={() => setChoisie(proposee)}><LibelleReprise proposee={proposee} choix={choix} /></button>
            </li>
          ))}
        </ul>
      )}
      <h3>{t("pharmacie.repriseModale.journal")}</h3>
      <JournalReprises id={antimicrobien.id} choix={choix} />
    </ModaleDialogue>
  );
}
