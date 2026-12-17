package dev.karny.glina;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.SocketException;

import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jline.utils.AttributedString;
import org.jline.utils.AttributedStringBuilder;
import org.jline.utils.AttributedStyle;


public class GlinaClient {
  private static DatagramSocket clientSocket;
  private static int sequenceNumber = 1;
  private static volatile int lastAck = 0;
  private static int lastIn = 0;
  private static Terminal terminal;
  private static LineReader reader;

  public static void runClient(InetSocketAddress to) {
    System.out.print("\033\143"); // clear
    
    // Scanner scn = new Scanner(System.in);
    try {
      terminal = TerminalBuilder.builder().system(true).build();
      reader = LineReaderBuilder.builder().terminal(terminal).build();

      clientSocket = new DatagramSocket();
      reader.printAbove("Sending data to " + to + ".");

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
        String line;
        try {
          line = reader.readLine("> ");
        }
        catch (UserInterruptException | EndOfFileException e) {
          break;
        }

        // System.out.print("\033[?2K"); // clear current line
        String s[] = line.trim().split(" ", 2);
        
        if (s[0].startsWith("/")) {
          if (s[0].substring(1).equals("quit")) {
            break;
          }
          else {
            reader.printAbove("Unknown command. Use /help for a list of available commands.");
          }
          continue;
        }
        if (s.length > 0) {
          sendPacket(s, to);
        }
        else {
          reader.printAbove("Empty command, try again.");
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
      if (terminal != null) {
        try {
          terminal.close();
        }
        catch (IOException e) {}
      }
    }
  }

  private static void receiverFunc() {
    try {
      while (true) {
        byte[] buf = new byte[Helper.MAX_LENGTH];
        DatagramPacket packet = new DatagramPacket(buf, buf.length);
        clientSocket.receive(packet);

        Msg msg = Msg.parse(packet.getData());
        if (msg == null) {
          continue;
        }
        
        if (msg.cmd().equals("ACK")) {
          try {
            lastAck = Integer.parseInt(msg.message());
          }
          catch (NumberFormatException e) {
            reader.printAbove("Invalid ACK number provided");
          }
          if (!Helper.VERBATIM) {
            continue;
          }
        }

        if (msg.sequence() > 0) {
          // incorrect order fix
          if (msg.sequence() > lastIn + 1) {
            continue;
          }
          // reduplicated message fix
          sendUnreliable(packet.getSocketAddress(), "ACK", String.valueOf(msg.sequence()));
          if (msg.sequence() <= lastIn) {
            continue;
          }
          lastIn = msg.sequence();
        }

        if (Helper.VERBATIM) {
          reader.printAbove(msg.asStr());
        }
        else if (msg.cmd().equals("PRINT")) {
          String response = msg.message();
          reader.printAbove(response);
        }
        else if (msg.cmd().equals("ERR")) {
          AttributedString response = new AttributedStringBuilder()
              .append(msg.message(), AttributedStyle.DEFAULT.foreground(AttributedStyle.RED))
              .toAttributedString();
          reader.printAbove(response);
        }
      }
    }
    catch (IOException e) {
      reader.printAbove("receiverFunc: " + e.getMessage() + 
          ";\nServer took too long to respond, terminating session...");
      try {
        terminal.close();
      }
      catch (IOException ee) {
        
      }
      System.exit(1);
    }
  }

  private static void sendPacket(String s[], InetSocketAddress to) throws IOException {
    String message = s.length > 1 ? s[1] : ""; 
    String cmd = abbreviate(s[0].toUpperCase());
    
    Msg data = new Msg(sequenceNumber, cmd, message);
    byte[] by = data.encode();

    for (int attempt = 0; attempt < Helper.MAX_RETRIES; ++attempt) {
      clientSocket.send(new DatagramPacket(by, by.length, to));
      long deadline = System.currentTimeMillis() + Helper.RETRY_PERIOD;
      while(System.currentTimeMillis() < deadline) {
        if (lastAck >= sequenceNumber) {
          sequenceNumber++;
          return;
        }
        try {
          Thread.sleep(50);
        }
        catch (InterruptedException e) {
          System.out.println("sendPacket: " + e.getMessage());
        }
      }
    }
    throw new IOException("Server isn't responding.");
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

  public static void sendReliable(SocketAddress to, String cmd, String str) throws IOException {
    Msg msg = new Msg(sequenceNumber, cmd.toUpperCase(), str);
    clientSocket.send(new DatagramPacket(
        msg.encode(), 
        msg.encode().length,
        to
    ));
  }

  public static void sendUnreliable(SocketAddress to, String cmd, String str) throws IOException {
    Msg msg = new Msg(0, cmd.toUpperCase(), str);
    clientSocket.send(new DatagramPacket(
        msg.encode(), 
        msg.encode().length,
        to
    ));
  }

  private static void ping(InetSocketAddress to) {
    while (true) {
      try {
        sendUnreliable(to, "PING", "");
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
    String toIp = args.length > 0 ? args[0] : "localhost";
    int toPort = args.length > 1 ? Integer.parseInt(args[1]) : 4445;
    var to = new InetSocketAddress(toIp, toPort);
    runClient(to);
  }
}
