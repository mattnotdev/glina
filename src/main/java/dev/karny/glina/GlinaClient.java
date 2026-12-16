package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class GlinaClient {
  private static int sequenceNumber = 1;

  public static void runClient(InetSocketAddress to) {
    System.out.print("\033\143"); // clear
    
    Scanner scn = new Scanner(System.in);
    try (DatagramSocket socket = new DatagramSocket()) {
      System.out.println("Sending data to " + to + ".");
      socket.setSoTimeout(1_000);
      while(true) {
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
          sendPacket(s, socket, to);
        }
        else {
          System.out.println("Empty command, try again.");
        }
      }
    }
    catch (SocketException e) {
      System.out.println("CLIENT ERROR: " + e.getMessage());
    }
    catch (IOException e) {
      System.out.println("CLIENT ERROR: " + e.getMessage());
    }
    scn.close();
  }

  private static void sendPacket(String s[], DatagramSocket socket, InetSocketAddress to) throws IOException {
    String message = s.length > 1 ? s[1] : ""; 
    String cmd = abbreviate(s[0].toUpperCase());

    // do sequence num logic somewhere here
    
    Msg data = new Msg(sequenceNumber, cmd, message);
    socket.send(new DatagramPacket(data.encode(), data.encode().length, to));
    byte[] buf = new byte[Helper.MAX_LENGTH];
    DatagramPacket packet = new DatagramPacket(buf, buf.length);
    socket.receive(packet);
    String response;
    if (Helper.VERBATIM) {
      response = new String(packet.getData(), StandardCharsets.UTF_8);
    }
    else {
      Msg msg = Msg.parse(packet.getData());
      response = msg.message();
    }
    System.out.println(response);
  }

  private static String abbreviate(String s) {
    // handle abbreviations here
    switch (s) {
      case "N" : return "NORTH";
      case "E" : return "EAST";
      case "S" : return "SOUTH";
      case "W" : return "WEST";
      default : return s;
    }
  }

  public static void main(String[] args) {
    String toIp = args.length > 1 ? args[0] : "localhost";
    int toPort = args.length > 2 ? Integer.parseInt(args[1]) : 4445;
    var to = new InetSocketAddress(toIp, toPort);
    runClient(to);
  }
}
