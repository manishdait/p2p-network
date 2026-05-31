# p2p-network (poc)
A P2P network demonstration built with Java and Docker, for studying socket-level architectures and P2P networking.
This project simulates a decentralized mesh network using a custom Node program and Docker.

## Architectural Overview
1. **Bootstrap Lifecycle:** New nodes boot up with zero info of the network except for a single entry-point (`BOOTSTRAP`) `eg seed:8080`. Upon connection the bootstrap node sends its knownNodes list.

2. **Gossip Sync:** A background execution tasks pick random entries from their knownNodes list every 10 seconds to connect, exchange states, and naturally discover multi-hop peers across the network.

## Run Using Maven Wrapper
Since the application looks for environment variables, export them before invoking the Maven runtime plugin executor:
```bash
# For seed node
export NODE_HOST=localhost
export NODE_PORT=8080
./mvnw exec:java -Dexec.mainClass="org.example.Main"

# For normal node
export NODE_HOST=localhost
export NODE_PORT=8081
export BOOTSTRAP=localhost:8080
./mvnw exec:java -Dexec.mainClass="org.example.Main"
```

## Local Simulation Deployment

To compile the multi-stage image and spin up an isolated 3-node localized topology on a user-defined Docker bridge network, run:

```bash
chmod +x deploy-mesh.sh
./deploy-mesh.sh
```

## Injecting a New Node
You can add new node to this network prototype dynamically while it is running.
To inject a fresh `Node 4` into the active running network, pass the environmental variables to a new container instance:
```bash
docker run -d \
  --name node4 \
  --hostname node4 \
  --network p2p-mesh \
  -e NODE_HOST=node4 \
  -e NODE_PORT=8083 \
  -e BOOTSTRAP=node2:8081 \
  -p 8083:8083 \
  p2p-node
```