package dev.karny.glina;

import java.nio.charset.StandardCharsets;

public record Msg (int sequence, String cmd, String message) {
  public static Msg parse(byte[] bytes) {
    String s = new String(bytes, StandardCharsets.UTF_8);
    String temp[] = s.split("\\|", 3);
    if (temp.length < 3) {
      return null;
    }
    try {
      int seq = Integer.parseInt(temp[0].trim());
      return new Msg(seq, temp[1].trim().toUpperCase(), temp[2].trim());
    }
    catch (NumberFormatException e) {
      return null;
    }
  }

  @Override
  public final String toString() {
    return this.sequence + "|" + this.cmd + "|" + this.message;
  }

  public String asStr() {
    return this.sequence + "|" + this.cmd + "|" + this.message;
  }

  public byte[] encode() {
    return (this.sequence + "|" + this.cmd + "|" + this.message)
        .getBytes(StandardCharsets.UTF_8);
  }
}