package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;

public class GlinaServer {
  static final int MAX_LENGTH = 1024;
  public static void main(String[] args) {
    try (DatagramSocket socket = new DatagramSocket(4445)) {
      System.out.println("glina running on localhost:4445");
      while(true) {
        byte[] buf = new byte[MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        socket.receive(packet);
        // int n = packet.getLength();
        Msg received = Msg.parse(packet.getData());
        System.out.println(packet.getSocketAddress() + " " + received.asStr());
        byte[] response = ("You said " + received.message()).getBytes();
        // var to = new InetSocketAddress(packet.getAddress(), packet.getPort());
        socket.send(new DatagramPacket(
            response, 
            received.encode().length,
            packet.getSocketAddress()));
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
