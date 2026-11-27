package ca.vinaitsolution.vinamedic.patient.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.patient.application.port.ChiffrementIdentifiants;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.Empreinte;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.TypeIdentifiantRef;
import ca.vinaitsolution.vinamedic.patient.domaine.valeur.ValeurChiffree;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Chiffrement réversible et déterministe pour les tests applicatifs (le vrai est testé à part). */
public final class ChiffrementIdentifiantsFactice implements ChiffrementIdentifiants {

    @Override
    public ValeurChiffree chiffrer(LocataireId locataire, TypeIdentifiantRef type, String valeurNormalisee) {
        return new ValeurChiffree(encoder(locataire.valeur() + "|" + valeurNormalisee));
    }

    @Override
    public Empreinte empreinte(LocataireId locataire, TypeIdentifiantRef type, String valeurNormalisee) {
        return new Empreinte(encoder(locataire.valeur() + "|" + type.valeur() + "|" + valeurNormalisee));
    }

    @Override
    public String dechiffrer(LocataireId locataire, TypeIdentifiantRef type, ValeurChiffree valeur) {
        String texte = new String(Base64.getDecoder().decode(valeur.encodee()), StandardCharsets.UTF_8);
        return texte.substring(texte.indexOf('|') + 1);
    }

    private static String encoder(String texte) {
        return Base64.getEncoder().encodeToString(texte.getBytes(StandardCharsets.UTF_8));
    }
}
