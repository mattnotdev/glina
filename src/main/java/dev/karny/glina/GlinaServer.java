package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

public class GlinaServer {
  private static DatagramSocket serverSocket;
  private static HashMap<String, Room> rooms;
  private static ArrayList<GlinaSession> activePlayers = new ArrayList<>();
  private record Inbound(SocketAddress from, Msg msg) {}
  private static final BlockingQueue<Inbound> queue = new LinkedBlockingQueue<>();
  private static final ConcurrentHashMap<SocketAddress, Integer> lastSeq = new ConcurrentHashMap<>();
  private static final HashMap<SocketAddress, Integer> nextOutSeq = new HashMap<>();
  private static final HashMap<SocketAddress, LinkedHashMap<Integer, Pending>> pending = new HashMap<>();

  private static class Pending {
    final Msg msg;
    long sentAt = System.currentTimeMillis();
    int retries = 0;
    Pending(Msg msg) {
      this.msg = msg;
    }
  }

  public static void loadData() {
    // very primitive approach but i can't be bothered with json rn
    // maybe ill change it in the future if i have time
    rooms = new HashMap<String, Room>();
    rooms.put("cellar", new Room(
        "cellar", "The Cellar",
        "It's extremely dark, your eyes dart about attempting to find anything they could latch onto, " +
        "however, they fail to do so. All you can tell is that the place is echoey, damp and uncomfortable. " +
        "You do spot a faint light to the <north>, though." // dodac kolorki poxniej?
    ));
    rooms.put("stairs", new Room(
        "stairs", "Torchlit Stairs",
        "You gather your thoughts. You're not entirely sure how you ended " +
        "up here, but you sure as hell don't want to stay. Luckily, the light seems brighter now, and " +
        "you see a way <up> a flight of stairs."
    ));
    rooms.put("tavern", new Room(
        "tavern", "Ye'old Tavern",
        "Your eyes can finally see clearly, still adjusting to the intense change of scenery. " +
        "You've ended up inside of a tavern, but it seems you're here at a quiet hour."
    ));
    rooms.get("cellar").exits.put("NORTH", "stairs"); // cellar -> stairs
    rooms.get("stairs").exits.put("UP", "tavern"); // stairs -> tavern
    rooms.get("stairs").exits.put("SOUTH", "cellar"); // stairs -> cellar
    rooms.get("tavern").exits.put("DOWN", "stairs"); // tavern -> stairs
  }

  public static void cmdHandler(SocketAddress to, Msg msg) throws IOException {
    GlinaSession player = checkSession(to);

    if (player != null) {
      player.refresh();
    }

    if (msg.cmd().equals("ACK")) {
      var p = pending.get(to);
      if (p != null) {
        try {
          p.remove(Integer.parseInt(msg.message()));
        }
        catch (NumberFormatException e) {
          System.out.println("cmdHandler: " + e.getMessage());
        }
      }
      return;
    }

    if (msg.cmd().equals("PING")) {
      pong(to);
      return;
    }

    if (player == null) {
      if (msg.cmd().equals("JOIN")) {
        joinCmd(to, msg);
      }
      else {
        sendReliable(to, "ERR", "You're not logged in! " + 
            "You have to <join> with a unique username first!");
      }
      return;
    }

    switch (msg.cmd()) {
      case "SAY" : sayCmd(player, msg);
          break;
      case "LOOK" : lookCmd(player, msg);
          break;
      case "NORTH" :
      case "EAST" :
      case "SOUTH" :
      case "WEST" :
      case "UP" :
      case "DOWN" : moveCmd(player, msg);
          break;
      default : unknownCmd(player, msg);
          break;
    }
  }

  public static void pong(SocketAddress to) throws IOException {
    sendUnreliable(to, "PONG", "");
  }

  // cmd to enter the server; only way to log in
  public static void joinCmd(SocketAddress to, Msg msg) throws IOException {
    // System.out.println("username length " + msg.message().length());
    if (msg.message().length() < 3) {
      sendReliable(to, "PRINT", "The name's too short! Should be at least 3 letters.");
      return;
    }
    if (msg.message().length() > 24) {
      sendReliable(to, "PRINT", "The name's too long! Shouldn't be longer than 24 letters.");
      return;
    }

    for (var p : activePlayers) {
      if (p.username.equals(msg.message())) {
        sendReliable(to, "PRINT", "Sorry, someone already goes by that name! "+
            "Try a different one.");
        return;
      }
    }

    GlinaSession newPlayer = new GlinaSession(msg.message(), to);
    activePlayers.add(newPlayer);
    sendReliable(to, "PRINT", "Success! You shall now be known as '" + msg.message() + 
        "'. Welcome!");
    System.out.println("New player added: " + newPlayer);
    rooms.get("cellar").present.add(newPlayer);
    newPlayer.room = "cellar";
    lookCmd(newPlayer, msg);
  }

  // requires logged in session
  public static void sayCmd(GlinaSession player, Msg msg) throws IOException {
    // currently only sent back to the player
    sendReliable(player.address, "PRINT", "You said " + msg.message());
    for (var p : rooms.get(player.room).present) {
      if (p.address.equals(player.address)) {
        continue;
      }
      if (p.room.equals(player.room)) {
        sendReliable(p.address, "PRINT", player.username + " said: " + msg.message());
      }
    }
  }

  public static void lookCmd(GlinaSession player, Msg msg) throws IOException {
    if (rooms.get(player.room) != null) {
      sendReliable(player.address, "PRINT", rooms.get(player.room).description);
    }
    else {
      System.out.println("ERROR: Player " + player + " is in an invalid room " + player.room);
      sendReliable(player.address, "ERR", "How did you get there? Are you in the void?");
    }
  }

  public static void moveCmd(GlinaSession player, Msg msg) throws IOException {
    if (rooms.get(player.room) != null) {
      if (rooms.get(player.room).exits.containsKey(msg.cmd())) {
        movePlayer(player, rooms.get(player.room).exits.get(msg.cmd()));
        sendReliable(player.address, "PRINT", "Moving " + msg.cmd() + "...");
        lookCmd(player, msg);
      }
    }
    else {
      System.out.println("ERROR: Player " + player + " is in an invalid room " + player.room);
      sendReliable(player.address, "ERR", "How did you end up there? Gone fishing?");
    }
  }
  
  public static void movePlayer(GlinaSession player, String newRoom) {
    rooms.get(player.room).present.remove(player);
    player.room = newRoom;
    rooms.get(newRoom).present.add(player);
  }

  // requires logged in session
  public static void unknownCmd(GlinaSession player, Msg msg) throws IOException {
    sendReliable(player.address, "PRINT", "I don't recognize the action '"+ msg.cmd() +"', sorry!");
  }
  
  public static void sendReliable(SocketAddress to, String cmd, String str) throws IOException {
    int seq = nextOutSeq.getOrDefault(to, 1);
    nextOutSeq.put(to, seq + 1);
    Msg msg = new Msg(seq, cmd.toUpperCase(), str);
    pending.computeIfAbsent(to, k -> new LinkedHashMap<>()).put(seq, new Pending(msg));

    send(to, msg);
  }

  public static void sendUnreliable(SocketAddress to, String cmd, String str) throws IOException {
    Msg msg = new Msg(0, cmd.toUpperCase(), str);
    send(to, msg);
  }

  private static void send(SocketAddress to, Msg msg) throws IOException {
    if (Math.random() < 0.3) return;
    byte[] b = msg.encode();
    serverSocket.send(new DatagramPacket(b, b.length, to));
  }

  public static GlinaSession checkSession(SocketAddress to) {
    for (var ses : activePlayers) {
      if (ses.address.equals(to)) {
        return ses;
      }
    }
    return null;
  }

  private static void retransmitTick() throws IOException {
    long now = System.currentTimeMillis();
    var dead = new ArrayList<SocketAddress>();

    for (var e : pending.entrySet()) {
      for (Pending p : e.getValue().values()) {
        if (now - p.sentAt < Helper.RETRY_PERIOD) {
          continue;
        }
        if (p.retries >= Helper.MAX_RETRIES) {
          dead.add(e.getKey()); 
          break;
        }
        p.retries++;
        p.sentAt = now;
        send(e.getKey(), p.msg);
      }
    }
    for (var addr : dead) {
      disconnect(addr, "Player hasn't responded to several commands");
    }
  }

  private static void timeoutTick() {
    long now = System.currentTimeMillis();
    var stale = new ArrayList<SocketAddress>();

    for (var s : activePlayers) {
      if (now - s.lastActivity > Helper.TIMEOUT_PERIOD * 3) {
        stale.add(s.address);
      }
    }
    for (var addr : stale) {
      disconnect(addr, "Player timed out; removing from list");
    }
  }

  private static void disconnect(SocketAddress addr, String reason) {
    GlinaSession s = checkSession(addr);
    if (s != null) {
      Room r = rooms.get(s.room);
      if (r != null) {
        r.present.remove(s);
      }
      activePlayers.remove(s);
      System.out.println(s + " has vanished without a trace. ("+ reason +")");
    }
    pending.remove(addr);
    nextOutSeq.remove(addr);
    lastSeq.remove(addr);
  }

  public static void main(String[] args) {
    System.out.print("\033\143");

    try {
      loadData();
      serverSocket = new DatagramSocket(4445);

      Thread gameQueue = new Thread(() -> {
        while (true) {
          try {
            Inbound in = queue.poll(100, TimeUnit.MILLISECONDS);
            if (in != null) {
              cmdHandler(in.from(), in.msg());
            }
            retransmitTick();
            timeoutTick();
          } 
          catch (Exception e) {
            System.out.println("SERVER TICK ERROR: " + e.getMessage());
          }
        }
      });
      gameQueue.start();

      System.out.println("glina running on localhost:4445");
      while(true) {
        byte[] buf = new byte[Helper.MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        serverSocket.receive(packet);
        Msg received = Msg.parse(packet.getData());
        var from = packet.getSocketAddress();
        if (received == null) {
          continue;
        }
        if (received.sequence() > 0) {
          sendUnreliable(from, "ACK", String.valueOf(received.sequence()));
          if (received.sequence() <= lastSeq.getOrDefault(from, 0)) {
            continue;
          }
          lastSeq.put(from, received.sequence());
        }

        System.out.println(from + " " + received.asStr());
        queue.offer(new Inbound(from, received));
      }
    }
    catch (Exception e) {
      System.out.println("SERVER ERROR: " + e.getMessage());
    }
    finally {
      serverSocket.close();
    }
  }
}
