import { useTranslation } from "react-i18next";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { EntreeJournalAcces } from "../../domaine/modele/JournalAcces";

interface Proprietes {
  readonly entree: EntreeJournalAcces;
  readonly onFermer: () => void;
}

/** Détail d'une entrée (EF-34) : méthode, détail, et son maillon — empreinte et empreinte précédente. */
export function ModaleEntreeJournalAcces({ entree, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const inconnu = t("identite.journalAcces.inconnu");
  return (
    <ModaleDialogue titre={t("identite.journalAcces.detail")} onFermer={onFermer}>
      <dl className="detail-maillon">
        <dt>{t("identite.journalAcces.methode")}</dt>
        <dd>{entree.methode === "" ? inconnu : entree.methode}</dd>
        <dt>{t("identite.journalAcces.detailEntree")}</dt>
        <dd>{entree.detail === "" ? inconnu : entree.detail}</dd>
        {entree.chainage === null ? (
          <>
            <dt>{t("identite.journalAcces.rang")}</dt>
            <dd>{t("identite.journalAcces.horsChaineExplication")}</dd>
          </>
        ) : (
          <>
            <dt>{t("identite.journalAcces.rang")}</dt>
            <dd>{entree.chainage.rang}</dd>
            <dt>{t("identite.journalAcces.empreinte")}</dt>
            <dd><code className="empreinte">{entree.chainage.empreinte}</code></dd>
            <dt>{t("identite.journalAcces.precedente")}</dt>
            <dd><code className="empreinte">{entree.chainage.precedente}</code></dd>
          </>
        )}
      </dl>
    </ModaleDialogue>
  );
}
