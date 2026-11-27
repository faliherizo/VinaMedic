import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { NavigationListe } from "../../../commun/ui/composant/NavigationListe";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useListePaginee } from "../../../commun/ui/composant/useListePaginee";
import { useChangerEtat } from "../../application/cas-utilisation/useCommandesAcces";
import { useRoles, useUtilisateurs } from "../../application/cas-utilisation/useLecturesAcces";
import type { Utilisateur } from "../../domaine/modele/Acces";
import { TableauUtilisateurs } from "../composant/TableauUtilisateurs";
import { ModaleIdentites } from "../modale/ModaleIdentites";
import { SectionSession } from "../composant/SectionSession";
import { ModaleAttributions } from "../modale/ModaleAttributions";
import { ModaleNouveauRole } from "../modale/ModaleNouveauRole";
import { ModaleNouvelUtilisateur } from "../modale/ModaleNouvelUtilisateur";

type Modale = { readonly nature: "role" } | { readonly nature: "utilisateur" }
  | { readonly nature: "acces" | "identites"; readonly utilisateur: Utilisateur };

function ModaleCourante({ modale, onFermer }: { readonly modale: Modale; readonly onFermer: () => void }) {
  switch (modale.nature) {
    case "role":
      return <ModaleNouveauRole onFermer={onFermer} />;
    case "utilisateur":
      return <ModaleNouvelUtilisateur onFermer={onFermer} />;
    case "acces":
      return <ModaleAttributions utilisateur={modale.utilisateur} onFermer={onFermer} />;
    case "identites":
      return <ModaleIdentites utilisateur={modale.utilisateur} onFermer={onFermer} />;
  }
}

/** Rôles du tenant et leurs permissions. */
function ListeRoles() {
  const { t } = useTranslation();
  const roles = useRoles();
  const liste = useListePaginee(roles.data ?? [], (role) => `${role.code} ${role.nom}`);
  if (roles.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (roles.isError) return <AlerteErreur erreur={roles.error} />;
  if (roles.data.length === 0) return <p>{t("identite.roles.aucun")}</p>;
  return (
    <NavigationListe liste={liste} total={roles.data.length}>
      <ul aria-label={t("identite.roles.titre")}>
        {liste.visibles.map((role) => <li key={role.id}>{`${role.code} — ${role.nom} : ${role.permissions.join(", ")}`}</li>)}
      </ul>
    </NavigationListe>
  );
}

/** Utilisateurs paginés côté serveur, avec leurs actions. */
function ListeUtilisateurs({ onAcces, onIdentites }: { readonly onAcces: (utilisateur: Utilisateur) => void;
  readonly onIdentites: (utilisateur: Utilisateur) => void; }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const utilisateurs = useUtilisateurs(page);
  const etat = useChangerEtat();
  if (utilisateurs.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (utilisateurs.isError) return <AlerteErreur erreur={utilisateurs.error} />;
  if (utilisateurs.data.elements.length === 0) return <p>{t("identite.utilisateurs.aucun")}</p>;
  return (
    <>
      {etat.isError && <AlerteErreur erreur={etat.error} />}
      <TableauUtilisateurs utilisateurs={utilisateurs.data.elements} onAcces={onAcces} onIdentites={onIdentites}
        onChangerEtat={(utilisateur) => etat.mutate({ utilisateur: utilisateur.id, actif: !utilisateur.estActif })} />
      <Pagination page={utilisateurs.data.page} totalPages={utilisateurs.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Administration des accès du tenant (MT-07, UI-14 / UI-27) : rôles, utilisateurs, attributions. */
export function PageAcces() {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("identite.titre")}</h1>
      <section aria-labelledby="titre-roles">
        <h2 id="titre-roles">{t("identite.roles.titre")}</h2>
        <button type="button" onClick={() => setModale({ nature: "role" })}>{t("identite.roles.nouveau")}</button>
        <ListeRoles />
      </section>
      <section aria-labelledby="titre-utilisateurs">
        <h2 id="titre-utilisateurs">{t("identite.utilisateurs.titre")}</h2>
        <button type="button" onClick={() => setModale({ nature: "utilisateur" })}>{t("identite.utilisateurs.nouveau")}</button>
        <ListeUtilisateurs onAcces={(utilisateur) => setModale({ nature: "acces", utilisateur })}
          onIdentites={(utilisateur) => setModale({ nature: "identites", utilisateur })} />
      </section>
      <SectionSession />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
