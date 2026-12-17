package dev.karny.glina;

import java.net.SocketAddress;

public class GlinaSession {
  public String username;
  public SocketAddress address;
  public String room;
  public long lastActivity;
  
  public GlinaSession(String username, SocketAddress address) {
    this.username = username;
    this.address = address;
    lastActivity = System.currentTimeMillis();
  }

  @Override
  public String toString() {
    return username + "@" + address;
  }

  public void refresh() {
    lastActivity = System.currentTimeMillis();
  }
}