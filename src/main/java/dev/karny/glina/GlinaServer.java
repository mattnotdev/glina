package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;

public class GlinaServer {
  private static DatagramSocket serverSocket;
  private static HashMap<String, Room> rooms;
  private static ArrayList<GlinaSession> activePlayers = new ArrayList<>();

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
        // "A drunkard's out cold, sitting near the bar, unresponsive. " +
        // "There appears to be at least one responsive person though, a tall, bulky, " +
        // "mustached man. You could probably approach him and <talk> to him." 
        // maybe later
    ));
    rooms.get("cellar").exits.put("NORTH", "stairs"); // cellar -> stairs
    rooms.get("stairs").exits.put("UP", "tavern"); // stairs -> tavern
    rooms.get("stairs").exits.put("SOUTH", "cellar"); // stairs -> cellar
    rooms.get("tavern").exits.put("DOWN", "stairs"); // tavern -> stairs
  }

  public static void cmdHandler(SocketAddress to, Msg msg) throws IOException {
    // System.out.println(msg.cmd());
    GlinaSession player = checkSession(to);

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
      // case "JOIN" : joinCmd(to, msg);
      //     break;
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
    sendReliable(to, "PONG", "");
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
  }

  // requires logged in session
  public static void sayCmd(GlinaSession player, Msg msg) throws IOException {
    // currently only sent back to the player
    sendReliable(player.address, "PRINT", "You said " + msg.message());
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
      }
    }
    else {
      System.out.println("ERROR: Player " + player + " is in an invalid room " + player.room);
      sendReliable(player.address, "ERR", "How did you end up there? Gone fishing?");
    }
    sendReliable(player.address, "PRINT", "Moving " + msg.cmd() + "...");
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
  
  // seq > 0; expects ACK response back
  // ^^^ to add
  public static void sendReliable(SocketAddress to, String cmd, String str) throws IOException {
    Msg msg = new Msg(1, cmd.toUpperCase(), str);
    serverSocket.send(new DatagramPacket(
        msg.encode(), 
        msg.encode().length,
        to
    ));
  }

  // seq = 0; mostly for ACK, doesn't expect to hear back
  // ^^^ to add
  public static void sendUnreliable() {
    //todo
  }

  public static GlinaSession checkSession(SocketAddress to) {
    for (var ses : activePlayers) {
      if (ses.address.equals(to)) {
        return ses;
      }
    }
    return null;
  }

  public static void main(String[] args) {
    System.out.print("\033\143");

    try {
      loadData();
      serverSocket = new DatagramSocket(4445);
      System.out.println("glina running on localhost:4445");
      while(true) {
        byte[] buf = new byte[Helper.MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        serverSocket.receive(packet);
        // int n = packet.getLength();
        Msg received = Msg.parse(packet.getData());
        System.out.println(packet.getSocketAddress() + " " + received.asStr());
        // System.out.println(received.cmd());
        cmdHandler(packet.getSocketAddress(), received);
      }
    }
    catch (SocketException e) {
      System.out.println("SERVER ERRROR: " + e.getMessage());
    }
    catch (IOException e) {
      System.out.println("SERVER ERROR: " + e.getMessage());
    }
    finally {
      serverSocket.close();
    }
  }
}
