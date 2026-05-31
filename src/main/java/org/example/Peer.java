package org.example;

import java.util.Objects;

public record Peer(String host, int port) {
  public Peer {
    Objects.requireNonNull(host, "host must not be null");
  }

  public static Peer fromString(String value) {
    Objects.requireNonNull(value, "value must not be null");
    String[] parts = value.split(":");
    return new Peer(parts[0].trim(), Integer.parseInt(parts[1].trim()));
  }

  @Override
  public String toString() {
    return host + ":" + port;
  }
}
