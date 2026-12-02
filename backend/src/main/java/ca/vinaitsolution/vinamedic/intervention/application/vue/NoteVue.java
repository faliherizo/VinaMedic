package ca.vinaitsolution.vinamedic.intervention.application.vue;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Note détaillée : identité, état, versions (contenu, auteur, instant) et signatures, version (ETag). */
public record NoteVue(UUID id, UUID interventionId, UUID patientId, UUID modeleId, String typeDocument, String etat,
                      List<VersionVue> versions, List<SignatureVue> signatures, long version) {

    /** Une version : rang, contenu, auteur, instant. */
    public record VersionVue(int no, String contenu, AuteurVue par, Instant le) {

        public VersionVue {
            Objects.requireNonNull(contenu, "contenu");
            Objects.requireNonNull(par, "par");
            Objects.requireNonNull(le, "le");
        }

        @Override
        public String toString() {
            return "VersionVue[no=" + no + "]";
        }
    }

    /** Une signature : version signée, signataire, instant, empreinte, algorithme et clé du sceau. */
    public record SignatureVue(int version, AuteurVue signataire, Instant le, String empreinte, String algorithme, String cle) {

        public SignatureVue {
            Objects.requireNonNull(signataire, "signataire");
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(empreinte, "empreinte");
            Objects.requireNonNull(algorithme, "algorithme");
            Objects.requireNonNull(cle, "cle");
        }
    }

    public NoteVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(interventionId, "interventionId");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(modeleId, "modeleId");
        Objects.requireNonNull(typeDocument, "typeDocument");
        Objects.requireNonNull(etat, "etat");
        versions = List.copyOf(versions);
        signatures = List.copyOf(signatures);
    }
}
