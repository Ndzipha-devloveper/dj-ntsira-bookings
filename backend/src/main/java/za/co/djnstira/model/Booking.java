package za.co.djnstira.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Booking {
    private Long id;
    private String customerName;
    private String email;
    private String phone;
    private String eventType;
    private LocalDate eventDate;
    private String eventLocation;
    private String message;
    private String status = "NEW";
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId(){
        return id;
    } 
    public void setId(Long id){
        this.id=id;
    }
    public String getCustomerName(){
        return customerName;
    } public void setCustomerName(String v){
        customerName=v;
    }
    public String getEmail(){
        return email;

    } public void setEmail(String v){
        email=v;
    }
    public String getPhone(){
        return phone;
    }
     public void setPhone(String v){
        phone=v;
    }

    public String getEventType(){
        return eventType;

    } 
    public void setEventType(String v){
        eventType=v;
    }
    
    public LocalDate getEventDate(){return eventDate;} public void setEventDate(LocalDate v){eventDate=v;}
    public String getEventLocation(){return eventLocation;} public void setEventLocation(String v){eventLocation=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public String getStatus(){return status;} public void setStatus(String v){status=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public void setCreatedAt(LocalDateTime v){createdAt=v;}
}