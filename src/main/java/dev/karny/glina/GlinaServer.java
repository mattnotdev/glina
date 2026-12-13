package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class GlinaServer {
  public static void cmdHandler(DatagramSocket from, SocketAddress to, Msg msg) throws IOException {
    // System.out.println(msg.cmd());
    switch (msg.cmd()) {
      case "SAY" : sayCmd(from, to, msg);
          break;
      default : unknownCmd(from, to, msg);
          break;
    }
  }

  public static void sayCmd(DatagramSocket from, SocketAddress to, Msg msg) throws IOException {
    // currently only sent back to the player
    byte[] response = ("You said " + msg.message())
        .getBytes(StandardCharsets.UTF_8);
    from.send(new DatagramPacket(
        response, 
        response.length,
        to
    ));
  }

  public static void unknownCmd(DatagramSocket from, SocketAddress to, Msg msg) throws IOException {
    byte[] response = ("I don't recognize that action, sorry!")
        .getBytes(StandardCharsets.UTF_8);
    // System.out.println(msg.asStr());
    from.send(new DatagramPacket(
        response,
        response.length,
        to
    ));
  }

  public static void main(String[] args) {
    System.out.print("\033\143");

    try (DatagramSocket socket = new DatagramSocket(4445)) {
      System.out.println("glina running on localhost:4445");
      while(true) {
        byte[] buf = new byte[Helper.MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        socket.receive(packet);
        // int n = packet.getLength();
        Msg received = Msg.parse(packet.getData());
        System.out.println(packet.getSocketAddress() + " " + received.asStr());
        System.out.println(received.cmd());
        cmdHandler(socket, packet.getSocketAddress(), received);
      }
    }
    catch (SocketException e) {
      System.out.println("SERVER ERRROR: " + e.getMessage());
    }
    catch (IOException e) {
      System.out.println("SERVER ERROR: " + e.getMessage());
    }
  }
}
