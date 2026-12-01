package za.co.djnstira.model;
import java.time.LocalDate;

public class Event {
 private Long id;
 private String title;
 private LocalDate eventDate;
 private String venue;
 private String city;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public LocalDate getEventDate(){return eventDate;} public void setEventDate(LocalDate v){eventDate=v;}
 public String getVenue(){return venue;} public void setVenue(String v){venue=v;}
 public String getCity(){return city;} public void setCity(String v){city=v;}
}