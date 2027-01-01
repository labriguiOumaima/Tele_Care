package com.telecare.serviceinterventions.entite;

public enum StatutIntervention {
    EN_ATTENTE_BENEFICIAIRE,
    EN_ATTENTE_ASSISTANT,
    AFFECTEE,      // equivalent de CONFIRMEE dans le TP
    SUR_PLACE,
    CLOTUREE,
    ANNULEE
}
