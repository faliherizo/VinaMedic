package ca.vinaitsolution.vinamedic.integration.doublure;

import ca.vinaitsolution.vinamedic.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.entite.MessageEntrant;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.CodeConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ConnecteurId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.DefinitionConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.MessageId;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.NomConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.ParametresConnecteur;
import ca.vinaitsolution.vinamedic.integration.domaine.valeur.StatutMessage;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public final class IntegrationFabrique {

    public static final Instant RECU = Instant.parse("2026-11-02T13:30:00Z");

    private IntegrationFabrique() {
    }

    public static Connecteur connecteur(LocataireId locataire, String code, UUID installation) {
        return new Connecteur(new ConnecteurId(UUID.randomUUID()), locataire, new Connecteur.Etat(
                new DefinitionConnecteur(new CodeConnecteur(code), new NomConnecteur("Clinibase Hull")),
                new ParametresConnecteur("CLINIBASE", installation, "DOSSIER", Optional.of("NAM")), true));
    }

    public static MessageEntrant message(Connecteur connecteur, String controle, StatutMessage statut) {
        return new MessageEntrant(new MessageId(UUID.randomUUID()), connecteur.locataire(), connecteur.id(),
                new MessageEntrant.Reception(controle, "A01", statut, statut == StatutMessage.EXCEPTION
                        ? Optional.of("integration.unite-inconnue") : Optional.empty(), RECU));
    }
}
