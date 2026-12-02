import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import type { CriteresRapport, TypeRapport } from "../../domaine/modele/Rapport";
import { filtresAdmis, valeursSaisies } from "../../domaine/regle/criteres";
import { ChampCritere } from "./ChampCritere";

interface Proprietes {
  readonly types: readonly TypeRapport[];
  readonly criteres: CriteresRapport;
  /** Messages de refus par champ (`type`, `periode`, `filtres`, `regroupement`), déjà traduits. */
  readonly messages: Readonly<Record<string, string>>;
  readonly onProduire: (criteres: CriteresRapport) => void;
}

function texte(formulaire: FormData, nom: string): string {
  const valeur = formulaire.get(nom);
  return typeof valeur === "string" ? valeur : "";
}

function criteresSaisis(formulaire: FormData, type: TypeRapport | undefined): CriteresRapport {
  const filtres = Object.fromEntries((type?.filtres ?? []).map((nom) => [nom, valeursSaisies(texte(formulaire, `filtre-${nom}`))]));
  return { type: type?.type ?? "", du: texte(formulaire, "du"), au: texte(formulaire, "au"), regroupement: texte(formulaire, "regroupement"),
    filtres: filtresAdmis(filtres, type?.filtres ?? []) };
}

/** Filtres admis par le type choisi : valeurs multiples séparées par des virgules (EF-04). */
function FiltresDuType({ type, criteres, messages }: { readonly type: TypeRapport; readonly criteres: CriteresRapport;
  readonly messages: Readonly<Record<string, string>> }) {
  const { t } = useTranslation();
  return (
    <fieldset>
      <legend>{t("rapport.formulaire.filtres")}</legend>
      {messages["filtres"] !== undefined && <p className="erreur-champ">{messages["filtres"]}</p>}
      {type.filtres.map((nom) => (
        <ChampCritere key={nom} libelle={t(`rapport.filtre.${nom}`)} message={messages[nom]} aide={t("rapport.formulaire.aideValeurs")}>
          {(attributs) => <input {...attributs} name={`filtre-${nom}`} type="text"
            defaultValue={(criteres.type === type.type ? criteres.filtres[nom] ?? [] : []).join(", ")} />}
        </ChampCritere>
      ))}
    </fieldset>
  );
}

function ChoixType({ types, choisi, message, onChoisir }: { readonly types: readonly TypeRapport[]; readonly choisi: string;
  readonly message: string | undefined; readonly onChoisir: (type: string) => void }) {
  const { t } = useTranslation();
  return (
    <ChampCritere libelle={t("rapport.formulaire.type")} message={message}>
      {(attributs) => (
        <select {...attributs} name="type" value={choisi} onChange={(evenement) => { onChoisir(evenement.currentTarget.value); }}>
          <option value="">{t("rapport.formulaire.choisirType")}</option>
          {types.map((candidat) => <option key={candidat.type} value={candidat.type}>{t(`rapport.type.${candidat.type}`)}</option>)}
        </select>
      )}
    </ChampCritere>
  );
}

function Periode({ criteres, message }: { readonly criteres: CriteresRapport; readonly message: string | undefined }) {
  const { t } = useTranslation();
  return (
    <div className="periode-rapport">
      <ChampCritere libelle={t("rapport.formulaire.du")} message={message}>
        {(attributs) => <input {...attributs} name="du" type="date" defaultValue={criteres.du} />}
      </ChampCritere>
      <ChampCritere libelle={t("rapport.formulaire.au")} message={undefined}>
        {(attributs) => <input {...attributs} name="au" type="date" defaultValue={criteres.au} />}
      </ChampCritere>
    </div>
  );
}

function Regroupement({ type, criteres, message }: { readonly type: TypeRapport; readonly criteres: CriteresRapport;
  readonly message: string | undefined }) {
  const { t } = useTranslation();
  return (
    <ChampCritere libelle={t("rapport.formulaire.regroupement")} message={message}>
      {(attributs) => (
        <select {...attributs} name="regroupement" defaultValue={criteres.type === type.type ? criteres.regroupement : ""}>
          {type.regroupements.map((code) => <option key={code} value={code}>{t(`rapport.regroupement.${code}`)}</option>)}
        </select>
      )}
    </ChampCritere>
  );
}

/**
 * Rapport ad hoc (EF-05) : type, période, regroupement et filtres du type. Le formulaire n'est pas contrôlé : produire le rapport
 * porte les critères dans l'adresse de l'écran, qui fait foi.
 */
export function FormulaireRapport({ types, criteres, messages, onProduire }: Proprietes) {
  const { t } = useTranslation();
  const [choisi, setChoisi] = useState(criteres.type);
  const type = types.find((candidat) => candidat.type === choisi);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    onProduire(criteresSaisis(new FormData(evenement.currentTarget), type));
  };
  return (
    <form noValidate onSubmit={soumettre} aria-labelledby="formulaire-rapport-titre">
      <h2 id="formulaire-rapport-titre">{t("rapport.formulaire.titre")}</h2>
      <ChoixType types={types} choisi={choisi} message={messages["type"]} onChoisir={setChoisi} />
      <Periode criteres={criteres} message={messages["periode"]} />
      {type !== undefined && (
        <>
          <Regroupement type={type} criteres={criteres} message={messages["regroupement"]} />
          <FiltresDuType key={type.type} type={type} criteres={criteres} messages={messages} />
        </>
      )}
      <div className="actions">
        <button type="submit">{t("rapport.formulaire.produire")}</button>
      </div>
    </form>
  );
}
