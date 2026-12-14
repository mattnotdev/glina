package dev.karny.glina;

import java.nio.charset.StandardCharsets;

public record Msg (int sequence, String cmd, String message) {
  public static Msg parse(byte[] bytes) {
    String s = new String(bytes, StandardCharsets.UTF_8);
    String temp[] = s.split("\\|", 3);
    int seq = Integer.parseInt(temp[0]);
    return new Msg(seq, temp[1], temp[2].trim());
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