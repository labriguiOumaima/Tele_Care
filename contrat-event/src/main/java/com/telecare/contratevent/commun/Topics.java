package com.telecare.contratevent.commun;

/** Les sept topics de la saga : intervention.<ce qui est traite>.<fait passe>. */
public final class Topics {
    public static final String CREEE = "intervention.creee";
    public static final String BENEFICIAIRE_VALIDE = "intervention.beneficiaire.valide";
    public static final String BENEFICIAIRE_REFUSE = "intervention.beneficiaire.refuse";
    public static final String ASSISTANT_RESERVE = "intervention.assistant.reserve";
    public static final String ASSISTANT_REFUSE = "intervention.assistant.refuse";
    public static final String CONFIRMEE = "intervention.confirmee";
    public static final String ANNULEE = "intervention.annulee";

    private Topics() {
    }
}
