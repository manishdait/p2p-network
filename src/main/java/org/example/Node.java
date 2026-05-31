package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Node {
  private final String host;
  private final int port;

  private ServerSocket serverSocket;

  private final Set<Peer> knownPeers = ConcurrentHashMap.newKeySet();
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  private volatile boolean running = true;

  public Node(final String host, final int port) {
    this.host = Objects.requireNonNull(host, "host must not be null");
    this.port = port;
  }

  public void init(Peer bootstrapNode) {
    IO.println("Starting P2P Node on " + host + ":" + port + "\n");

    new Thread(this::startTcpServer).start();

    if (bootstrapNode != null) {
      connectPeer(bootstrapNode);
    }

    executor.submit(this::startGossipSync);
    executor.submit(this::startPing);
  }

  private void startTcpServer() {
    try {
      this.serverSocket = new ServerSocket(port);

      while (running) {
        Socket socket = serverSocket.accept();
        executor.submit(() -> handleTcpSocket(socket));
      }
    } catch (IOException e) {
      IO.println("TCP Server Error: " + e.getMessage());
    }
  }

  private void handleTcpSocket(final Socket socket) {
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
         PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
      String message = reader.readLine();

      if (message.startsWith("HANDSHAKE:")) {
        Peer peer = Peer.fromString(message.substring("HANDSHAKE:".length()));

        if (!peer.host().equals(this.host) || peer.port() != this.port) {
          if (knownPeers.add(peer)) {
            IO.println("\n[Discovery] Connected with peer: " + peer);
            writer.println("PEER_LIST:" + knownPeers.toString());
          }
        }
      } else if (message.startsWith("LEAVE:")) {
        Peer peer = Peer.fromString(message.substring("LEAVE:".length()));

        knownPeers.remove(peer);
        IO.println("\n[Discovery] Peer left" + peer);
      } else {
        IO.println("\n[Message]: " +  message);
      }

    } catch (IOException e) {
      // Node diss-connect message
    }
  }

  private void connectPeer(Peer target) {
    try (Socket socket = new Socket(target.host(), target.port())) {
      PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
      BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

      writer.println("HANDSHAKE:" + this.host +":"+ this.port);
      knownPeers.add(target);

      String response = reader.readLine();
      if (response.startsWith("PEER_LIST:")) {
        String list = response.replace("PEER_LIST:[", "").replace("]", "");

        if (!list.isEmpty()) {
          for (String value : list.split(",")) {
            Peer peer = Peer.fromString(value);

            if (!peer.host().equals(this.host) || peer.port() != this.port) {
              knownPeers.add(peer);
            }
          }
        }
      }

      IO.println("\n[Discovery] Current network peers: " + knownPeers);
    } catch (IOException e) {
      IO.println("\n[Discovery] Failed to connect peer: " + target);
    }
  }

  private void startGossipSync() {
    while (running) {
      try {
        Thread.sleep(10000);

        if (knownPeers.isEmpty()) {
          continue;
        }

        List<Peer> ports = new ArrayList<>(knownPeers);
        Peer targetPort = ports.get(new Random().nextInt(ports.size()));
        connectPeer(targetPort);
      } catch (Exception e) {
        // Ignore
      }
    }
  }

  private void startPing() {
    while (running) {
      try {
        Thread.sleep(15000);

        for (Peer peer : knownPeers) {
          executor.submit(() -> {
            try (Socket socket = new Socket(peer.host(), peer.port());
                 PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
              writer.println("PING-FROM: " + this.host + ":" + this.port + ": Hello Node");
            } catch (IOException e) {
              // Peer id offline
            }
          });
        }

      } catch (Exception e) {
        // Ignore
      }
    }
  }

  public void close() throws Exception {
    if (!running) {
      return;
    }
    running = false;

    IO.println("Shutting down P2P Node on " + this.host + ":" + this.port + "...");

    for (Peer peer : knownPeers) {
      executor.submit(() -> {
        try (Socket socket = new Socket(peer.host(), peer.port());
             PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
          writer.println("LEAVE:" + this.host + ":" + this.port);
        } catch (IOException e) {
          // Peer id offline
        }
      });
    }

    if (serverSocket != null && !serverSocket.isClosed()) {
      try {
        serverSocket.close();
      } catch (IOException e) {
        // Ignore
      }
    }

    executor.shutdown();
    IO.println("Node successfully closed.");
  }
}
