package com.telecare.serviceinterventions.lecture;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="alerte_vue")
public class AlerteVue {
    @Id private Long id;
    private String type;
    private String gravite;
    private String statut;
    @Column(length=2000) private String protocoleEtapes;
    private Integer protocoleNiveauPriorite;
    private LocalDateTime actualiseeLe;
    @Version private Long version;
    protected AlerteVue(){}
    public AlerteVue(Long id){this.id=id;}
    public void actualiser(String type,String gravite,String statut,String etapes,Integer priorite,LocalDateTime date) {
        if(actualiseeLe!=null && (date==null || date.isBefore(actualiseeLe))) return;
        this.type=type;this.gravite=gravite;this.statut=statut;
        if(etapes!=null) this.protocoleEtapes=etapes;
        if(priorite!=null) this.protocoleNiveauPriorite=priorite;
        this.actualiseeLe=date;
    }
    public String getType(){return type;}
    public String getGravite(){return gravite;}
    public String getStatut(){return statut;}
    public String getProtocoleEtapes(){return protocoleEtapes;}
    public Integer getProtocoleNiveauPriorite(){return protocoleNiveauPriorite;}
}
