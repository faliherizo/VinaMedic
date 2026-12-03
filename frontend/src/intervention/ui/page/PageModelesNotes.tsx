import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useEcrireNote, useModelesNotes, useParametresSignature, useTypeAssuranceMaladie, useTypesIdentifiant }
  from "../../application/cas-utilisation/useNotes";
import type { ModeleNote } from "../../domaine/modele/Note";
import { STRATEGIES_SIGNATURE, type ApplicationVinaSign, type CertificatEtablissement } from "../../domaine/modele/Signature";
import { libelleEnLangue } from "../../domaine/regle/notes";
import { ModaleModeleNote } from "../modale/ModaleModeleNote";

/** Type d'identifiant imprimé comme NAM sur les notes (EF-16) ; aucun : la note s'imprime sans NAM. */
function ParametresNotes() {
  const { t, i18n } = useTranslation();
  const types = useTypesIdentifiant();
  const designe = useTypeAssuranceMaladie();
  const designation = useEcrireNote((gateway, formulaire: FormData) => {
    const type = valeurDuChamp(formulaire, "typeAssuranceMaladie");
    return gateway.designerTypeAssuranceMaladie(type === "" ? null : type);
  });
  return (
    <section aria-labelledby="parametres-notes-titre">
      <h2 id="parametres-notes-titre">{t("intervention.modeles.parametres.titre")}</h2>
      <p>{t("intervention.modeles.parametres.explication")}</p>
      {types.isError && <AlerteErreur erreur={types.error} />}
      {designation.isError && <AlerteErreur erreur={designation.error} />}
      <p role="status">{designation.isSuccess ? t("intervention.modeles.parametres.enregistre") : ""}</p>
      {types.isSuccess && designe.isSuccess && (
        <form noValidate onSubmit={(evenement) => { evenement.preventDefault(); designation.mutate(new FormData(evenement.currentTarget)); }}>
          <ChampSelection libelle={t("intervention.modeles.parametres.typeNam")} nom="typeAssuranceMaladie" erreur={designation.error}
            optionVide={t("intervention.modeles.parametres.aucun")} valeurInitiale={designe.data ?? ""}
            options={types.data.map((type) => ({ valeur: type.id, libelle: libelleEnLangue(type.libelles, i18n.language, type.code) }))} />
          <button type="submit" disabled={designation.isPending}>{t("intervention.modeles.parametres.enregistrer")}</button>
        </form>
      )}
    </section>
  );
}

/** Certificat de l'établissement déclaré au coffre (VM-13d) : sujet, émetteur, validité, empreinte ; jamais la clé. */
function FicheCertificat({ certificat }: { readonly certificat: CertificatEtablissement }) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "medium" });
  return (
    <dl>
      <dt>{t("intervention.modeles.signature.sujet")}</dt><dd>{certificat.sujet}</dd>
      <dt>{t("intervention.modeles.signature.emetteur")}</dt><dd>{certificat.emetteur}</dd>
      <dt>{t("intervention.modeles.signature.validite")}</dt>
      <dd>{t("intervention.modeles.signature.periode", { du: date.format(new Date(certificat.valideDu)),
        au: date.format(new Date(certificat.valideAu)) })}</dd>
      <dt>{t("intervention.modeles.signature.empreinte")}</dt><dd>{certificat.empreinte}</dd>
    </dl>
  );
}

/** Application VinaSign déclarée (VM-13e) : serveur et identifiant client, jamais la clé. */
function FicheVinaSign({ application }: { readonly application: ApplicationVinaSign }) {
  const { t } = useTranslation();
  return (
    <dl aria-label={t("intervention.modeles.signature.vinaSign.titre")}>
      <dt>{t("intervention.modeles.signature.vinaSign.serveur")}</dt><dd>{application.serveur}</dd>
      <dt>{t("intervention.modeles.signature.vinaSign.client")}</dt><dd>{application.clientId}</dd>
    </dl>
  );
}

/**
 * Qui scelle les notes signées (VM-13d, ADR 0061 ; VM-13e, ADR 0062) : la plateforme, le certificat de l'établissement remis au coffre
 * de l'éditeur, ou le cachet VinaSign de l'organisation ; sans certificat ou sans application déclarés, le serveur refuse ce choix
 * (409), et la section le dit avant qu'on le tente.
 */
function SignatureNotes() {
  const { t } = useTranslation();
  const parametres = useParametresSignature();
  const choix = useEcrireNote((gateway, formulaire: FormData) => gateway.definirSignature(valeurDuChamp(formulaire, "strategieSignature")));
  return (
    <section aria-labelledby="signature-notes-titre">
      <h2 id="signature-notes-titre">{t("intervention.modeles.signature.titre")}</h2>
      <p>{t("intervention.modeles.signature.explication")}</p>
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {choix.isError && <AlerteErreur erreur={choix.error} />}
      <p role="status">{choix.isSuccess ? t("intervention.modeles.signature.enregistre") : ""}</p>
      {parametres.isSuccess && (
        <>
          {parametres.data.certificat === null ? <p>{t("intervention.modeles.signature.aucunCertificat")}</p>
            : <FicheCertificat certificat={parametres.data.certificat} />}
          {parametres.data.vinaSign === null ? <p>{t("intervention.modeles.signature.vinaSign.aucune")}</p>
            : <FicheVinaSign application={parametres.data.vinaSign} />}
          <form noValidate onSubmit={(evenement) => { evenement.preventDefault(); choix.mutate(new FormData(evenement.currentTarget)); }}>
            <ChampSelection libelle={t("intervention.modeles.signature.strategie")} nom="strategieSignature" erreur={choix.error}
              valeurInitiale={parametres.data.strategie}
              options={STRATEGIES_SIGNATURE.map((strategie) => ({ valeur: strategie,
                libelle: t(`intervention.modeles.signature.strategies.${strategie}`) }))} />
            <button type="submit" disabled={choix.isPending}>{t("intervention.modeles.signature.enregistrer")}</button>
          </form>
        </>
      )}
    </section>
  );
}

function TableauModeles({ modeles, onModifier }: { readonly modeles: readonly ModeleNote[]; readonly onModifier: (modele: ModeleNote) => void }) {
  const { t, i18n } = useTranslation();
  return (
    <table>
      <caption>{t("intervention.modeles.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("intervention.modeles.colonnes.code")}</th><th scope="col">{t("intervention.modeles.colonnes.libelle")}</th>
          <th scope="col">{t("intervention.modeles.colonnes.typeDocument")}</th><th scope="col">{t("intervention.modeles.colonnes.etat")}</th>
          <th scope="col">{t("intervention.modeles.colonnes.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {modeles.map((modele) => (
          <tr key={modele.id}>
            <td>{modele.code}</td>
            <td>{libelleEnLangue(modele.libelles, i18n.language, modele.code)}</td>
            <td>{modele.typeDocument}</td>
            <td>{modele.estActif ? t("intervention.modeles.actif") : t("intervention.modeles.inactif")}</td>
            <td><button type="button" onClick={() => onModifier(modele)}>{t("intervention.modeles.modifier", { code: modele.code })}</button></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Modèles de note du tenant (VM-13, EF-14) : liste par code, création et modification en modale native (version lue), et type
 * d'identifiant imprimé comme NAM (EF-16), et qui scelle les notes signées (VM-13d).
 */
export function PageModelesNotes() {
  const { t } = useTranslation();
  const modeles = useModelesNotes();
  const [ouvert, setOuvert] = useState<{ readonly modele: ModeleNote | null } | null>(null);
  return (
    <main>
      <h1>{t("intervention.modeles.titre")}</h1>
      <p>{t("intervention.modeles.explication")}</p>
      <div className="actions">
        <button type="button" onClick={() => setOuvert({ modele: null })}>{t("intervention.modeles.nouveau")}</button>
      </div>
      <p role="status">{modeles.isPending ? t("commun.chargement")
        : t("intervention.modeles.nombre", { count: modeles.data?.length ?? 0 })}</p>
      {modeles.isError && <AlerteErreur erreur={modeles.error} />}
      {modeles.isSuccess && modeles.data.length > 0 && <TableauModeles modeles={modeles.data} onModifier={(modele) => setOuvert({ modele })} />}
      <ParametresNotes />
      <SignatureNotes />
      {ouvert !== null && <ModaleModeleNote modele={ouvert.modele} onFermer={() => setOuvert(null)} />}
    </main>
  );
}
