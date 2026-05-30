package org.example;

import java.util.Scanner;

public class Main {
  static void main(String[] args) {
    if (args.length < 1) {
      IO.println("Please provide a TCP port number to run this node.");
      return;
    }

    int tcpPort = Integer.parseInt(args[0]);
    Integer bootstrapPort = args.length == 2? Integer.parseInt(args[1]) : null;
    Node node = new Node(tcpPort);

    new Thread(() -> node.init(bootstrapPort)).start();

    Scanner scan = new Scanner(System.in);
    while (scan.hasNext()) {
      String opt = scan.next();

      switch (opt.toLowerCase()) {
        case "exit": return;
        case "list": IO.println(node.getKnownPeers());
        default: IO.println("Invalid operation");
      }
    }
  }
}
