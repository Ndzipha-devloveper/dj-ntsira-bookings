package za.co.djnstira.model;

public class Track {
 private Long id;
 private String title;
 private String category;
 private String audioUrl;
 private String description;
 public Long getId(){return id;} public void setId(Long v){id=v;}
 public String getTitle(){return title;} public void setTitle(String v){title=v;}
 public String getCategory(){return category;} public void setCategory(String v){category=v;}
 public String getAudioUrl(){return audioUrl;} public void setAudioUrl(String v){audioUrl=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;}
}