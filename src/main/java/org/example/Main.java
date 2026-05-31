package org.example;

public class Main {
  static void main(String[] args) throws Exception {
    String host = System.getenv().getOrDefault("NODE_HOST", "localhost");
    String port = System.getenv().getOrDefault("NODE_PORT", "8080");
    String bootstrapAddress = System.getenv("BOOTSTRAP");

    Node node = new Node(host, Integer.parseInt(port));

    Peer bootstrap = bootstrapAddress != null? Peer.fromString(bootstrapAddress) : null;
    new Thread(() -> node.init(bootstrap)).start();

    Runtime.getRuntime().addShutdownHook(new Thread(() -> {
      try {
        node.close();
      } catch (Exception e) {
        e.printStackTrace();
      }
    }));
  }
}
