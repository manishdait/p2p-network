package org.example;

public class Main {
  static void main(String[] args) {
    if (args.length < 1) {
      IO.println("Please provide a TCP port number to run this node.");
      return;
    }

    int tcpPort = Integer.parseInt(args[0]);
    Integer bootstrapPort = args.length == 2? Integer.parseInt(args[1]) : null;
    new Node(tcpPort).init(bootstrapPort);
  }
}
