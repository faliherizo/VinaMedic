package ca.vinaitsolution.vinamedic.integration.domaine.valeur;

/** Message HL7 v2 analysé : son événement (MSH-9.2) et son identifiant de contrôle (MSH-10, clé d'idempotence). */
public sealed interface MessageHl7 permits MessageAdt, MessageOru, MessageAdministration, MessageOrdonnance,
        MessagePharmacieIncomplet {

    String evenement();

    String controle();
}
