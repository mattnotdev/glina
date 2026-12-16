package dev.karny.glina;

import java.util.ArrayList;
import java.util.HashMap;

public class Room {
  public String id;
  public String name;
  public String description;
  public HashMap<String, String> exits = new HashMap<>();
  public ArrayList<GlinaSession> present = new ArrayList<>(); // change string to player class when added

  public Room(String id, String name, String description) {
    this.id = id;
    this.name = name;
    this.description = description;
  }
}
