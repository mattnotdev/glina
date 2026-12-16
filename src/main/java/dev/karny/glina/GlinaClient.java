package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class GlinaClient {
  private static DatagramSocket clientSocket;
  private static int sequenceNumber = 1;

  public static void runClient(InetSocketAddress to) {
    System.out.print("\033\143"); // clear
    
    Scanner scn = new Scanner(System.in);
    try {
      clientSocket = new DatagramSocket();
      System.out.println("Sending data to " + to + ".");

      clientSocket.setSoTimeout(Helper.TIMEOUT_PERIOD);
      Thread receiverThread = new Thread(() -> receiverFunc());
      receiverThread.setDaemon(true);
      receiverThread.start();

      Thread pingThread = new Thread(() -> ping(to));
      pingThread.setDaemon(true);
      pingThread.start();
      
      while(true) {
        if (receiverThread.getState() == Thread.State.TERMINATED) {
          throw new IOException("Server timed out, terminating session...");
        }
        System.out.print("> ");
        // System.out.print("\033[?2K"); // clear current line
        String s[] = scn.nextLine().trim().split(" ", 2);
        System.out.flush();
        
        if (s[0].startsWith("/")) {
          if (s[0].substring(1).equals("quit")) {
            break;
          }
          else {
            System.out.println("Unknown command. Use /help for a list of available commands.");
          }
          continue;
        }
        if (s.length > 0) {
          sendPacket(s, to);
        }
        else {
          System.out.println("Empty command, try again.");
        }
      }
    }
    catch (SocketException e) {
      System.out.println("CLIENT ERROR: " + e.getMessage());
      return;
    }
    catch (IOException e) {
      System.out.println("CLIENT ERROR: " + e.getMessage());
      return;
    }
    finally {
      scn.close();
    }
  }

  private static void receiverFunc() {
    try {
      while (true) {
        byte[] buf = new byte[Helper.MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        clientSocket.receive(packet);
        if (Helper.VERBATIM) {
          String response = new String(packet.getData(), StandardCharsets.UTF_8);
          System.out.println(response);
        }
        else {
          Msg msg = Msg.parse(packet.getData());
          if (msg.cmd().equals("PRINT")) {
            String response = msg.message();
            System.out.println(response);
          }
        }
      }
    }
    catch (IOException e) {
      System.out.println("receiverFunc: " + e.getMessage() + 
          ";\nServer took too long to respond, terminating session...");
      System.exit(1);
    }
  }

  private static void sendPacket(String s[], InetSocketAddress to) throws IOException {
    String message = s.length > 1 ? s[1] : ""; 
    String cmd = abbreviate(s[0].toUpperCase());

    // do sequence num logic somewhere here
    
    Msg data = new Msg(sequenceNumber, cmd, message);
    clientSocket.send(new DatagramPacket(data.encode(), data.encode().length, to));
  }

  private static String abbreviate(String s) {
    // handle abbreviations here
    switch (s) {
      case "N" : return "NORTH";
      case "E" : return "EAST";
      case "S" : return "SOUTH";
      case "W" : return "WEST";
      case "U" : return "UP";
      case "D" : return "DOWN";
      default : return s;
    }
  }

  // seq > 0; expects ACK response back
  // ^^^ to add
  public static void sendReliable(SocketAddress to, String cmd, String str) throws IOException {
    Msg msg = new Msg(1, cmd.toUpperCase(), str);
    clientSocket.send(new DatagramPacket(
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

  private static void ping(InetSocketAddress to) {
    while (true) {
      try {
        sendReliable(to, "PING", "");
        Thread.sleep(5_000);
      }
      catch (InterruptedException e) {
        System.out.println("pingPong error: " + e.getMessage());
      }
      catch (IOException e) {
        System.out.println("pingPong error: " + e.getMessage());
      }
    }
  }

  public static void main(String[] args) {
    String toIp = args.length > 1 ? args[0] : "localhost";
    int toPort = args.length > 2 ? Integer.parseInt(args[1]) : 4445;
    var to = new InetSocketAddress(toIp, toPort);
    runClient(to);
  }
}
