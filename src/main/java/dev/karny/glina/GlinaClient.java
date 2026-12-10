package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class GlinaClient {
  public static void main(String[] args) {
    Scanner scn = new Scanner(System.in);
    try (DatagramSocket socket = new DatagramSocket()) {
      socket.setSoTimeout(1_000);
      while(true) {
        System.out.print("> ");
        String s[] = scn.nextLine().split(" ", 2);
        if (s[0].startsWith("/")) {
          if (s[0].substring(1).equals("quit")) {
            break;
          }
        }
        
        Msg data = new Msg(1, s[0], s[1]);
        var to = new InetSocketAddress("localhost", 4445);
        socket.send(new DatagramPacket(data.encode(), data.encode().length, to));
        byte[] buf = new byte[1024];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        socket.receive(packet);
        String response = new String(packet.getData(), StandardCharsets.UTF_8);
        System.out.println(response);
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
}
