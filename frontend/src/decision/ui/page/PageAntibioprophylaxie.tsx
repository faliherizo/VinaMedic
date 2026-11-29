import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useChirurgiesPeriode, useConformite } from "../../application/cas-utilisation/useProphylaxie";
import type { Periode } from "../../domaine/modele/Prophylaxie";
import { periodeParDefaut } from "../../domaine/regle/prophylaxie";
import { TableauChirurgies } from "../composant/TableauChirurgies";
import { TableauConformite } from "../composant/TableauConformite";

/** Message de la région d'état : chargement, nombre de chirurgies de la période ; rien sur une erreur (annoncée à part). */
function statutConformite(conformite: ReturnType<typeof useConformite>, t: ReturnType<typeof useTranslation>["t"]): string {
  if (conformite.isPending) return t("commun.chargement");
  if (conformite.isError) return "";
  return t("decision.prophylaxie.conformite.chirurgies", { count: conformite.data.chirurgies });
}

/** Conformité par règle de la période : une région `status` unique, présente dans tous les états (WCAG 4.1.3). */
function Conformite({ periode }: { readonly periode: Periode }) {
  const { t } = useTranslation();
  const conformite = useConformite(periode);
  return (
    <section aria-labelledby="titre-conformite">
      <h2 id="titre-conformite">{t("decision.prophylaxie.conformite.titre")}</h2>
      <p role="status">{statutConformite(conformite, t)}</p>
      {conformite.isError && <AlerteErreur erreur={conformite.error} />}
      {conformite.isSuccess && conformite.data.regles.length === 0 && <p>{t("decision.prophylaxie.conformite.aucuneRegle")}</p>}
      {conformite.isSuccess && conformite.data.regles.length > 0 && <TableauConformite regles={conformite.data.regles} />}
    </section>
  );
}

/** Cas chirurgicaux de la période, paginés côté serveur, chacun relié au dossier de son usager. */
function CasDeLaPeriode({ periode }: { readonly periode: Periode }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const chirurgies = useChirurgiesPeriode(periode, page);
  return (
    <section aria-labelledby="titre-cas-periode">
      <h2 id="titre-cas-periode">{t("decision.prophylaxie.page.casPeriode")}</h2>
      {chirurgies.isPending && <p>{t("commun.chargement")}</p>}
      {chirurgies.isError && <AlerteErreur erreur={chirurgies.error} />}
      {chirurgies.isSuccess && chirurgies.data.elements.length === 0 && <p>{t("decision.prophylaxie.cas.aucun")}</p>}
      {chirurgies.isSuccess && chirurgies.data.elements.length > 0 && (
        <>
          <TableauChirurgies chirurgies={chirurgies.data.elements} avecLienUsager />
          <Pagination page={chirurgies.data.page} totalPages={chirurgies.data.totalPages} onChanger={setPage} />
        </>
      )}
    </section>
  );
}

/**
 * Antibioprophylaxie chirurgicale (VM-11, EF-28, DV-2.27) : surveillance qualitative d'une période d'incision (30 derniers jours par
 * défaut) — conformité par règle, taux écrit en texte — et cas chirurgicaux de la période.
 */
export function PageAntibioprophylaxie() {
  const { t } = useTranslation();
  const [periode, setPeriode] = useState<Periode>(() => periodeParDefaut(new Date()));
  const appliquer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    setPeriode({ du: valeurDuChamp(formulaire, "du"), au: valeurDuChamp(formulaire, "au") });
  };
  return (
    <main>
      <h1>{t("decision.prophylaxie.page.titre")}</h1>
      <p>{t("decision.prophylaxie.page.explication")}</p>
      <form onSubmit={appliquer} noValidate aria-labelledby="titre-periode">
        <h2 id="titre-periode">{t("decision.prophylaxie.page.periode")}</h2>
        <ChampFormulaire libelle={t("decision.prophylaxie.page.du")} nom="du" type="date" erreur={null} valeurInitiale={periode.du} />
        <ChampFormulaire libelle={t("decision.prophylaxie.page.au")} nom="au" type="date" erreur={null} valeurInitiale={periode.au} />
        <button type="submit">{t("decision.prophylaxie.page.afficher")}</button>
      </form>
      <Conformite periode={periode} />
      <CasDeLaPeriode key={`${periode.du}|${periode.au}`} periode={periode} />
    </main>
  );
}
