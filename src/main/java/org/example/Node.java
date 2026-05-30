package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Node {
  private final int tcpPort;
  private final Set<Integer> knownPeers = ConcurrentHashMap.newKeySet();
  private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

  public Node(final int tcpPort) {
    this.tcpPort = tcpPort;
  }

  public void init(Integer bootstrapPort) {
    IO.println("Starting Node on TCP Port: " + tcpPort);
    new Thread(this::startTcpServer).start();

    if (bootstrapPort != null) {
      connectPeer(bootstrapPort);
    }

    executor.submit(this::startGossipSync);
  }

  private void startTcpServer() {
    try (ServerSocket serverSocket = new ServerSocket(tcpPort)) {
      while (true) {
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
        int peerPort = Integer.parseInt(message.split(":")[1].trim());
        if (peerPort != this.tcpPort) {
          if (knownPeers.add(peerPort)) {
            IO.println("\n[Discovery] Connected directly with Peer: " + peerPort);
            writer.println("PEER_LIST:" + knownPeers.toString());
          }
        }
      } else {
        IO.println("\n[Message]: " +  message);
      }

    } catch (IOException e) {
      // Node diss-connect message
    }
  }

  private void connectPeer(int targetPort) {
    try (Socket socket = new Socket("localhost", targetPort)) {
      PrintWriter writer = new PrintWriter(socket.getOutputStream(), true);
      BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

      writer.println("HANDSHAKE:" + this.tcpPort);
      knownPeers.add(targetPort);

      String response = reader.readLine();
      if (response.startsWith("PEER_LIST:")) {
        String list = response.replace("PEER_LIST:[", "").replace("]", "");

        if (!list.isEmpty()) {
          for (String port : list.split(",")) {
            int peerPort = Integer.parseInt(port.trim());
            if (peerPort != this.tcpPort) {
              knownPeers.add(peerPort);
            }
          }
        }
      }

      IO.println("[Discovery] Successfully bootstrapped! Current network peers: " + knownPeers);
    } catch (IOException e) {
      IO.println("[Discovery] Failed to connect to bootstrap peer on port" + targetPort);
    }
  }

  private void startGossipSync() {
    while (true) {
      try {
        Thread.sleep(10000);

        if (knownPeers.isEmpty()) {
          continue;
        }

        List<Integer> ports = new ArrayList<>(knownPeers);
        int targetPort = ports.get(new Random().nextInt(ports.size()));
        connectPeer(targetPort);
      } catch (Exception e) {
        // Ignore
      }
    }
  }

  public String getKnownPeers() {
    return this.knownPeers.toString();
  }
}
