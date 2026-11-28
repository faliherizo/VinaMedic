import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { AlerteConflitVersion } from "../../../commun/ui/composant/AlerteConflitVersion";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { usePriorites } from "../../application/cas-utilisation/useAlertes";
import { useEcrireDecision } from "../../application/cas-utilisation/useEcrireDecision";
import { useStrategies } from "../../application/cas-utilisation/useRegles";
import { useRelireRegle } from "../../application/cas-utilisation/useRelire";
import type { RegleDepistage, Strategie } from "../../domaine/modele/Decision";
import { ChampsContenuRegle, lireContenu } from "../composant/ChampsContenuRegle";

interface Proprietes {
  /** Règle dont on rédige une nouvelle version ; absente pour une nouvelle règle. */
  readonly regle?: RegleDepistage;
  readonly onFermer: () => void;
}

/** Identité d'une nouvelle règle : code et nom bilingue (le français est obligatoire). */
function ChampsIdentite({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  return (
    <>
      <ChampFormulaire libelle={t("decision.redaction.code")} nom="code" erreur={erreur} />
      <ChampFormulaire libelle={t("decision.redaction.libelleFrancais")} nom="libelles" erreur={erreur} />
      <ChampFormulaire libelle={t("decision.redaction.libelleAnglais")} nom="libelleAnglais" erreur={erreur} />
    </>
  );
}

/** Stratégie de la saisie : celle choisie à l'écran, sinon celle de la version de départ. */
function strategieDe(formulaire: FormData, choisie: Strategie | undefined, strategies: readonly Strategie[] | undefined) {
  return choisie ?? strategies?.find((candidate) => candidate.code === valeurDuChamp(formulaire, "strategie"));
}

/** Enregistrement du brouillon : nouvelle version de la règle sur la version lue, ou nouvelle règle. */
function useEnregistrement(regle: RegleDepistage | undefined, version: number, strategie: (formulaire: FormData) => Strategie | undefined) {
  return useEcrireDecision(async (gateway, formulaire: FormData) => {
    const contenu = lireContenu(formulaire, strategie(formulaire));
    if (regle !== undefined) return gateway.redigerVersion(regle.id, contenu, version);
    await gateway.creerRegle({ code: valeurDuChamp(formulaire, "code"), libelleFrancais: valeurDuChamp(formulaire, "libelles"),
      libelleAnglais: valeurDuChamp(formulaire, "libelleAnglais"), contenu });
  });
}

/** Erreur de l'enregistrement : conflit de version nommant l'auteur (avec rechargement), ou erreur annoncée. */
function ErreurEnregistrement({ erreur, enRechargement, onRecharger }: { readonly erreur: Error | null;
  readonly enRechargement: boolean; readonly onRecharger: () => void; }) {
  const conflit = erreur instanceof ErreurApi ? erreur.conflit : null;
  if (conflit !== null) return <AlerteConflitVersion conflit={conflit} enRechargement={enRechargement} onRecharger={onRecharger} />;
  return erreur === null ? null : <AlerteErreur erreur={erreur} />;
}

/**
 * Rédaction d'un brouillon (EF-23) : nouvelle règle (code, nom) ou nouvelle version d'une règle, partant de sa dernière version.
 * Chaque erreur du serveur s'affiche sous son champ, paramètres compris ; une version dépassée est annoncée en nommant l'auteur.
 */
export function ModaleRedactionRegle({ regle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const strategies = useStrategies();
  const priorites = usePriorites();
  const [choisie, setChoisie] = useState<Strategie | undefined>(undefined);
  const [version, setVersion] = useState(regle === undefined ? 0 : regle.version);
  const relecture = useRelireRegle(regle === undefined ? "" : regle.id);
  const ecriture = useEnregistrement(regle, version, (formulaire) => strategieDe(formulaire, choisie, strategies.data));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    ecriture.mutate(new FormData(evenement.currentTarget), { onSuccess: onFermer });
  };
  const recharger = () => relecture.mutate(undefined, { onSuccess: (relue) => { setVersion(relue.version); ecriture.reset(); } });
  const titre = regle === undefined ? t("decision.redaction.titreCreation") : t("decision.redaction.titreVersion", { code: regle.code });
  return (
    <ModaleDialogue titre={titre} onFermer={onFermer}>
      <p>{t("decision.redaction.explication")}</p>
      <ErreurEnregistrement erreur={ecriture.error} enRechargement={relecture.isPending} onRecharger={recharger} />
      <form onSubmit={soumettre} noValidate>
        {regle === undefined && <ChampsIdentite erreur={ecriture.error} />}
        <ChampsContenuRegle strategies={strategies.data ?? []} priorites={priorites.data ?? []} erreur={ecriture.error}
          depart={regle?.versions.at(-1)} onStrategie={setChoisie} />
        <button type="submit" disabled={ecriture.isPending}>{t("decision.redaction.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
