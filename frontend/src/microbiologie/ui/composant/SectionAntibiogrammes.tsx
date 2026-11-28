import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAntibiogrammes } from "../../application/cas-utilisation/useAntibiogrammes";
import type { PageAntibiogrammes } from "../../domaine/modele/Antibiogramme";
import { culturesDe, type Culture } from "../../domaine/regle/culture";
import { TableauAntibiogramme } from "./TableauAntibiogramme";
import { useLibellesAntibiogramme } from "../../application/cas-utilisation/useLibellesAntibiogramme";
import { VersionsAnterieures } from "./VersionsAnterieures";

function CarteCulture({ culture }: { readonly culture: Culture }) {
  const { t, i18n } = useTranslation();
  const libelles = useLibellesAntibiogramme(t, i18n.language);
  const titre = `culture-${culture.resultatId}`;
  return (
    <article aria-labelledby={titre} className="culture">
      <h4 id={titre}>{t("microbiologie.culture", { culture: culture.identifiantSource })}</h4>
      <p>{t("microbiologie.preleveLe", { moment: libelles.moment(culture.preleveLe) })}</p>
      <TableauAntibiogramme culture={culture} />
      {culture.isolats.map((isolat) => <VersionsAnterieures key={isolat.antibiogramme.id} isolat={isolat} />)}
    </article>
  );
}

function Contenu({ page, onChanger }: { readonly page: PageAntibiogrammes; readonly onChanger: (page: number) => void }) {
  const { t } = useTranslation();
  if (page.total === 0) return <p>{t("microbiologie.aucun")}</p>;
  return (
    <>
      {culturesDe(page.elements).map((culture) => <CarteCulture key={culture.resultatId} culture={culture} />)}
      {page.totalPages > 1 && <Pagination page={page.page} totalPages={page.totalPages} onChanger={onChanger} />}
    </>
  );
}

/** Antibiogrammes reçus de l'usager (VM-05, CA-10) : par culture, antibiotique × isolat sur la version courante, versions antérieures. */
export function SectionAntibiogrammes() {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  const [page, setPage] = useState(1);
  const antibiogrammes = useAntibiogrammes(id, page);
  return (
    <section aria-labelledby="titre-antibiogrammes">
      <h3 id="titre-antibiogrammes">{t("microbiologie.titre")}</h3>
      {antibiogrammes.isPending && <p role="status">{t("commun.chargement")}</p>}
      {antibiogrammes.isError && <AlerteErreur erreur={antibiogrammes.error} />}
      {antibiogrammes.data !== undefined && <Contenu page={antibiogrammes.data} onChanger={setPage} />}
    </section>
  );
}
