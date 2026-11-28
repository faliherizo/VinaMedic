import { useTranslation } from "react-i18next";
import type { Connecteur, MessageEnException } from "../../domaine/modele/Integration";

interface Proprietes {
  readonly messages: readonly MessageEnException[];
  readonly connecteurs: readonly Connecteur[];
  /** Absent sans `integration.administrer` : le rejeu n'est pas proposé (VM-04). */
  readonly onRejouer?: (message: MessageEnException) => void;
}

/** Rejeu d'un message dont le contenu est conservé ; sinon, la source doit le renvoyer (message antérieur à VM-04). */
function ActionRejeu({ message, onRejouer }: { readonly message: MessageEnException; readonly onRejouer: (message: MessageEnException) => void }) {
  const { t } = useTranslation();
  if (!message.estRejouable) return <>{t("integration.exceptions.nonRejouable")}</>;
  return (
    <button type="button" onClick={() => onRejouer(message)}>
      {t("integration.exceptions.rejouer", { controle: message.controle })}
    </button>
  );
}

/**
 * Messages en exception (UI-23) : en-tête et motif traduit. Après correction de la configuration, un message conservé se rejoue
 * (VM-04, CA-5) ; un autre est renvoyé par la source.
 */
export function TableauExceptions({ messages, connecteurs, onRejouer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const date = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  const codeDe = (id: string) => connecteurs.find((connecteur) => connecteur.id === id)?.code ?? "—";
  return (
    <table>
      <thead>
        <tr>
          <th scope="col">{t("integration.exceptions.colonne.recuLe")}</th>
          <th scope="col">{t("integration.exceptions.colonne.connecteur")}</th>
          <th scope="col">{t("integration.exceptions.colonne.message")}</th>
          <th scope="col">{t("integration.exceptions.colonne.motif")}</th>
          {onRejouer !== undefined && <th scope="col">{t("integration.exceptions.colonne.actions")}</th>}
        </tr>
      </thead>
      <tbody>
        {messages.map((message) => (
          <tr key={message.id}>
            <td>{date.format(new Date(message.recuLe))}</td>
            <td>{codeDe(message.connecteurId)}</td>
            <td>{`${message.evenement} · ${message.controle}`}</td>
            <td>{t(`commun.erreur.${message.motif}`)}</td>
            {onRejouer !== undefined && <td><ActionRejeu message={message} onRejouer={onRejouer} /></td>}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
