package ca.vinaitsolution.vinamedic.parcours.domaine.valeur;

/** Permissions définies par le module parcours (ADR 0007) : attribuables par les rôles du tenant, par portée (MT-07). */
public enum PermissionParcours {
    LIRE("parcours.lire");

    private final String code;

    PermissionParcours(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
