package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ce qu'imprime le PDF d'une note (EF-16) : en-tête de l'usager (contenu minimal), type de document, texte de la version courante et
 * mention de signature. Renseignements de santé : remis au rendu, jamais conservés ni journalisés ; aucun dans {@code toString}.
 */
public record DocumentNoteVue(Usager usager, TypeDocument typeDocument, String contenu, Optional<Signature> signature, Edition edition) {

    /** Contenu minimal de l'usager : dossier, admission, NAM, nom, prénom, naissance, sexe. */
    public record Usager(Optional<String> dossier, Optional<String> admission, Optional<String> assuranceMaladie, String nom,
                         String prenom, LocalDate dateNaissance, Optional<String> sexe) {

        public Usager {
            Objects.requireNonNull(dossier, "dossier");
            Objects.requireNonNull(admission, "admission");
            Objects.requireNonNull(assuranceMaladie, "assuranceMaladie");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(prenom, "prenom");
            Objects.requireNonNull(dateNaissance, "dateNaissance");
            Objects.requireNonNull(sexe, "sexe");
        }

        @Override
        public String toString() {
            return "Usager[***]";
        }
    }

    /** Type de document : code imprimé en code à barres, libellé. */
    public record TypeDocument(String code, String libelle) {

        public TypeDocument {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(libelle, "libelle");
        }
    }

    /** Mention de signature : signataire nommé, instant, version, empreinte. */
    public record Signature(String signataire, Instant le, int version, String empreinte) {

        public Signature {
            Objects.requireNonNull(signataire, "signataire");
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(empreinte, "empreinte");
        }
    }

    /** Langue du document, instant de production et version imprimée. */
    public record Edition(String langue, Instant produitLe, int version) {

        public Edition {
            Objects.requireNonNull(langue, "langue");
            Objects.requireNonNull(produitLe, "produitLe");
        }
    }

    public DocumentNoteVue {
        Objects.requireNonNull(usager, "usager");
        Objects.requireNonNull(typeDocument, "typeDocument");
        Objects.requireNonNull(contenu, "contenu");
        Objects.requireNonNull(signature, "signature");
        Objects.requireNonNull(edition, "edition");
    }

    @Override
    public String toString() {
        return "DocumentNoteVue[" + typeDocument.code() + "]";
    }
}
