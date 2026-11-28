package ca.vinaitsolution.vinamedic.integration.domaine.exception;

import ca.vinaitsolution.vinamedic.commun.domaine.exception.RefusTemporaire;

import java.time.Duration;

/**
 * Une réception concurrente du même message (MSH-10) tient sa trace plus longtemps que l'attente admise (VM-04b) : rien n'est
 * consigné ni mis en quarantaine ; la réponse est un refus temporaire (503 et {@code Retry-After} en HTTP, ACK AR en MLLP) que la
 * source rejoue — l'idempotence MSH-10 absorbera le doublon.
 */
public class ReceptionOccupee extends RefusTemporaire {

    public static final String CODE = "integration.message.reception-occupee";

    public ReceptionOccupee(Duration reessayerDans) {
        super(CODE, reessayerDans);
    }
}
