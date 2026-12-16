package dev.karny.glina;

import java.net.SocketAddress;

public class GlinaSession {
  public String username;
  public SocketAddress address;
  public String room;
  
  public GlinaSession(String username, SocketAddress address) {
    this.username = username;
    this.address = address;
  }

  @Override
  public String toString() {
    return username + "@" + address;
  }
}