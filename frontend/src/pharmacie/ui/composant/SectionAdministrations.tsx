import { useState } from "react";
import { useTranslation } from "react-i18next";
import { useParams } from "react-router";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useAdministrationsPatient } from "../../application/cas-utilisation/useAdministrationsPatient";
import type { AdministrationPatient } from "../../domaine/modele/Administration";

/**
 * Une administration : date-heure et quantité selon la langue ; l'état est écrit en toutes lettres (jamais la seule couleur), une
 * administration remplacée ou annulée par la source reste lisible.
 */
function LigneAdministration({ administration }: { readonly administration: AdministrationPatient }) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium", timeStyle: "short" });
  const nombre = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 4 });
  const { abreviation, antimicrobienCode, libelles } = administration;
  return (
    <tr>
      <td>{date.format(new Date(administration.administreeLe))}</td>
      <td>{`${abreviation} — ${libelleTraduit(libelles, i18n.language, antimicrobienCode)}`}</td>
      <td>{t("pharmacie.administrations.quantite", { quantite: nombre.format(administration.quantite), unite: administration.unite })}</td>
      <td>{administration.voie}</td>
      <td>{administration.frequence ?? t("pharmacie.administrations.sansFrequence")}</td>
      <td>{t(`pharmacie.administrations.etat.${administration.etat}`)}</td>
    </tr>
  );
}

const COLONNES = ["administreeLe", "molecule", "quantite", "voie", "frequence", "etat"] as const;

function TableauAdministrations({ administrations }: { readonly administrations: readonly AdministrationPatient[] }) {
  const { t } = useTranslation();
  return (
    <table>
      <caption>{t("pharmacie.administrations.libelleTableau")}</caption>
      <thead>
        <tr>{COLONNES.map((colonne) => <th key={colonne} scope="col">{t(`pharmacie.administrations.colonne.${colonne}`)}</th>)}</tr>
      </thead>
      <tbody>
        {administrations.map((administration) => <LigneAdministration key={administration.id} administration={administration} />)}
      </tbody>
    </table>
  );
}

/** États de la liste paginée côté serveur : chargement, erreur annoncée, aucune administration, tableau et pagination. */
function ListeAdministrations({ patient }: { readonly patient: string }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const administrations = useAdministrationsPatient(patient, page);
  if (administrations.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (administrations.isError) return <AlerteErreur erreur={administrations.error} />;
  if (administrations.data.elements.length === 0) return <p>{t("pharmacie.administrations.aucune")}</p>;
  return (
    <>
      <TableauAdministrations administrations={administrations.data.elements} />
      <Pagination page={administrations.data.page} totalPages={administrations.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Antibiotiques administrés à l'usager (VM-04, EF-25), reçus de la pharmacie : section composée dans la fiche patient. */
export function SectionAdministrations() {
  const { t } = useTranslation();
  const { id = "" } = useParams();
  return (
    <section aria-labelledby="titre-administrations">
      <h3 id="titre-administrations">{t("pharmacie.administrations.titre")}</h3>
      <ListeAdministrations patient={id} />
    </section>
  );
}
