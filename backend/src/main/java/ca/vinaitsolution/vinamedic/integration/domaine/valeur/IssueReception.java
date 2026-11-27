package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Issue d'un message reçu par un transport sans jeton (ST-15 règle 5) : acceptée, en erreur (motif stable) ou rejetée (motif stable). */
public sealed interface IssueReception {

    CodeAccuse code();

    Optional<String> motif();

    /** Appliqué, sans effet ou doublon déjà traité. */
    record Acceptee() implements IssueReception {

        @Override
        public CodeAccuse code() {
            return CodeAccuse.AA;
        }

        @Override
        public Optional<String> motif() {
            return Optional.empty();
        }
    }

    /** Mis en exception (visible dans UI-23) : le motif est le code stable de l'exception. */
    record EnErreur(String raison) implements IssueReception {

        public EnErreur {
            Objects.requireNonNull(raison, "raison");
        }

        @Override
        public CodeAccuse code() {
            return CodeAccuse.AE;
        }

        @Override
        public Optional<String> motif() {
            return Optional.of(raison);
        }
    }

    /** Illisible, connecteur ou tenant refusé, erreur technique : rien n'est journalisé ni appliqué. */
    record Rejetee(String raison) implements IssueReception {

        public Rejetee {
            Objects.requireNonNull(raison, "raison");
        }

        @Override
        public CodeAccuse code() {
            return CodeAccuse.AR;
        }

        @Override
        public Optional<String> motif() {
            return Optional.of(raison);
        }
    }
}
