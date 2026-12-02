package ca.vinaitsolution.vinamedic.intervention.infrastructure.pdf.adaptateur;

import ca.vinaitsolution.vinamedic.commun.infrastructure.codebarre.Code128;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.Coupure;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.PolicesPdf;
import ca.vinaitsolution.vinamedic.commun.infrastructure.pdf.StructurePdf;
import ca.vinaitsolution.vinamedic.intervention.application.port.RenduNotePdf;
import ca.vinaitsolution.vinamedic.intervention.application.vue.DocumentNoteVue;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSString;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;
import org.apache.pdfbox.pdmodel.graphics.color.PDOutputIntent;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.springframework.context.MessageSource;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiFunction;

/**
 * PDF d'une note évolutive (EF-16, ADR 0054) : PDF/A-2b balisé (PDF/UA visé), Noto Sans incorporée, profil sRGB en intention de
 * sortie. Contenu minimal de l'usager, chaque numéro exigé suivi de son code à barres Code 128 (dessiné en artefact : la valeur est
 * écrite en clair juste au-dessus), puis le texte de la version imprimée et la mention de signature. Libellés tirés des messages du
 * serveur dans la langue de la personne.
 */
public final class RenduNotePdfAdaptateur implements RenduNotePdf {

    static final String PREFIXE = "intervention.note.pdf.";
    static final float MARGE = 54;
    static final float TITRE = 16;
    static final float SOUS_TITRE = 12;
    static final float TEXTE = 10;
    static final float PIED = 8;
    static final float INTERLIGNE = 1.35f;
    static final float MODULE = 0.9f;
    static final float HAUTEUR_BARRES = 26;
    static final String SRGB = "sRGB IEC61966-2.1";
    private static final DateTimeFormatter INSTANT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final MessageSource messages;
    private final Polices polices;
    private final ZoneId fuseau;

    /** Police Noto Sans normale et grasse (TrueType), lues une fois au démarrage. */
    public static final class Polices {

        private final byte[] normale;
        private final byte[] grasse;

        public Polices(byte[] normale, byte[] grasse) {
            this.normale = normale.clone();
            this.grasse = grasse.clone();
        }

        byte[] normale() {
            return normale.clone();
        }

        byte[] grasse() {
            return grasse.clone();
        }
    }

    public RenduNotePdfAdaptateur(MessageSource messages, Polices polices, ZoneId fuseau) {
        this.messages = messages;
        this.polices = polices;
        this.fuseau = fuseau;
    }

    @Override
    public byte[] produire(DocumentNoteVue document) {
        Locale langue = Locale.forLanguageTag(document.edition().langue());
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            String titre = document.typeDocument().libelle();
            StructurePdf structure = StructurePdf.preparer(pdf, titre, document.edition().langue());
            archivable(pdf, titre + "|" + document.edition().produitLe());
            Redacteur redacteur = new Redacteur(pdf, PolicesPdf.charger(pdf, polices.normale(), polices.grasse()), structure);
            redacteur.nouvellePage();
            redacteur.ecrire("H1", titre, true, TITRE);
            usager(redacteur, document, langue);
            redacteur.ecrire("H2", texte("contenu", langue), true, SOUS_TITRE);
            document.contenu().lines().filter(ligne -> !ligne.isBlank()).forEach(ligne -> redacteur.ecrire("P", ligne, false, TEXTE));
            redacteur.ecrire("P", signature(document, langue), true, TEXTE);
            String produitLe = INSTANT.format(document.edition().produitLe().atZone(fuseau));
            redacteur.achever((numero, total) -> texte("pied", langue, produitLe, numero, total));
            structure.achever();
            pdf.save(sortie);
            return sortie.toByteArray();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    private void usager(Redacteur redacteur, DocumentNoteVue document, Locale langue) throws IOException {
        DocumentNoteVue.Usager usager = document.usager();
        String nonRenseigne = texte("non-renseigne", langue);
        redacteur.champ(texte("dossier", langue), usager.dossier(), nonRenseigne);
        redacteur.champ(texte("admission", langue), usager.admission(), nonRenseigne);
        redacteur.ecrire("P", texte("nam", langue) + " : " + usager.assuranceMaladie().orElse(nonRenseigne), false, TEXTE);
        redacteur.ecrire("P", texte("nom", langue) + " : " + usager.nom(), false, TEXTE);
        redacteur.ecrire("P", texte("prenom", langue) + " : " + usager.prenom(), false, TEXTE);
        redacteur.ecrire("P", texte("naissance", langue) + " : " + usager.dateNaissance(), false, TEXTE);
        redacteur.ecrire("P", texte("sexe", langue) + " : " + usager.sexe().orElse(nonRenseigne), false, TEXTE);
        redacteur.champ(texte("type-document", langue), Optional.of(document.typeDocument().code()), nonRenseigne);
    }

    private String signature(DocumentNoteVue document, Locale langue) {
        return document.signature().map(signee -> texte("signature", langue, signee.signataire(),
                        INSTANT.format(signee.le().atZone(fuseau)), Integer.toString(signee.version()), signee.empreinte().substring(0, 16)))
                .orElseGet(() -> texte("brouillon", langue, Integer.toString(document.edition().version())));
    }

    private String texte(String cle, Locale langue, Object... arguments) {
        return messages.getMessage(PREFIXE + cle, arguments, langue);
    }

    /** PDF/A-2b : intention de sortie sRGB et identifiant de fichier stable pour le même contenu et la même édition. */
    private static void archivable(PDDocument pdf, String graine) throws IOException {
        PDOutputIntent intention = new PDOutputIntent(pdf, new ByteArrayInputStream(ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData()));
        intention.setInfo(SRGB);
        intention.setOutputCondition(SRGB);
        intention.setOutputConditionIdentifier(SRGB);
        intention.setRegistryName("http://www.color.org");
        pdf.getDocumentCatalog().addOutputIntent(intention);
        byte[] octets = graine.getBytes(StandardCharsets.UTF_8);
        SHA256Digest sha256 = new SHA256Digest();
        sha256.update(octets, 0, octets.length);
        byte[] empreinte = new byte[sha256.getDigestSize()];
        sha256.doFinal(empreinte, 0);
        COSArray identifiant = new COSArray();
        identifiant.add(new COSString(Arrays.copyOf(empreinte, 16)));
        identifiant.add(new COSString(Arrays.copyOf(empreinte, 16)));
        pdf.getDocument().getTrailer().setItem(COSName.ID, identifiant);
    }

    /** Mise en page d'une colonne de texte, pages ajoutées au besoin, chaque bloc balisé dans l'ordre de lecture. */
    static final class Redacteur {

        private final PDDocument pdf;
        private final PolicesPdf polices;
        private final StructurePdf structure;
        private PDPage page;
        private PDPageContentStream flux;
        private float y;

        Redacteur(PDDocument pdf, PolicesPdf polices, StructurePdf structure) {
            this.pdf = pdf;
            this.polices = polices;
            this.structure = structure;
        }

        void nouvellePage() throws IOException {
            if (flux != null) {
                flux.close();
            }
            page = new PDPage(PDRectangle.LETTER);
            pdf.addPage(page);
            structure.declarer(page);
            flux = new PDPageContentStream(pdf, page);
            y = page.getMediaBox().getHeight() - MARGE;
        }

        /** Bloc de texte coupé à la largeur utile ; un bloc coupé par un saut de page continue dans un élément du même type. */
        void ecrire(String type, String texte, boolean estGras, float taille) {
            try {
                float largeur = page.getMediaBox().getWidth() - 2 * MARGE;
                List<String> lignes = Coupure.lignes(polices.affichable(texte), largeur, morceau -> polices.largeur(morceau, estGras, taille));
                PDStructureElement element = StructurePdf.enfant(structure.document(), type);
                for (String ligne : lignes) {
                    if (y - taille * INTERLIGNE < MARGE + 2 * PIED) {
                        nouvellePage();
                        element = StructurePdf.enfant(structure.document(), type);
                    }
                    flux.beginMarkedContent(COSName.getPDFName(type), structure.marquer(element));
                    flux.beginText();
                    flux.setFont(polices.police(estGras), taille);
                    flux.newLineAtOffset(MARGE, y - taille);
                    flux.showText(ligne);
                    flux.endText();
                    flux.endMarkedContent();
                    y -= taille * INTERLIGNE;
                }
                y -= taille / 2;
            } catch (IOException erreur) {
                throw new UncheckedIOException(erreur);
            }
        }

        /** Champ « libellé : valeur » suivi du code à barres de la valeur (Code 128, artefact) ; valeur absente : sans code. */
        void champ(String libelle, Optional<String> valeur, String nonRenseigne) throws IOException {
            ecrire("P", libelle + " : " + valeur.orElse(nonRenseigne), false, TEXTE);
            Optional<List<Integer>> largeurs = valeur.flatMap(Redacteur::encodable);
            if (largeurs.isEmpty()) {
                return;
            }
            if (y - HAUTEUR_BARRES < MARGE + 2 * PIED) {
                nouvellePage();
            }
            flux.beginMarkedContent(COSName.ARTIFACT, StructurePdf.artefact("Layout"));
            float x = MARGE + 10 * MODULE;
            boolean estBarre = true;
            for (int modules : largeurs.get()) {
                if (estBarre) {
                    flux.addRect(x, y - HAUTEUR_BARRES, modules * MODULE, HAUTEUR_BARRES);
                }
                x += modules * MODULE;
                estBarre = !estBarre;
            }
            flux.fill();
            flux.endMarkedContent();
            y -= HAUTEUR_BARRES + TEXTE;
        }

        private static Optional<List<Integer>> encodable(String valeur) {
            try {
                return Optional.of(Code128.largeurs(valeur));
            } catch (IllegalArgumentException horsJeu) {
                return Optional.empty();
            }
        }

        /** Ferme la dernière page et écrit « produit le … — page n de N » en pied de chaque page, en artefact de pagination. */
        void achever(BiFunction<Integer, Integer, String> pied) throws IOException {
            flux.close();
            int total = pdf.getNumberOfPages();
            for (int numero = 1; numero <= total; numero++) {
                try (PDPageContentStream bas = new PDPageContentStream(pdf, pdf.getPage(numero - 1),
                        PDPageContentStream.AppendMode.APPEND, true)) {
                    bas.beginMarkedContent(COSName.ARTIFACT, StructurePdf.artefact("Pagination"));
                    bas.beginText();
                    bas.setFont(polices.police(false), PIED);
                    bas.newLineAtOffset(MARGE, MARGE / 2);
                    bas.showText(polices.affichable(pied.apply(numero, total)));
                    bas.endText();
                    bas.endMarkedContent();
                }
            }
        }
    }
}
