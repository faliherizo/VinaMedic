package ca.vinaitsolution.vinamedic.patient.api.dto;

public record ValeurDemasqueeReponse(String valeur) {

    @Override
    public String toString() {
        return "ValeurDemasqueeReponse[***]";
    }
}
