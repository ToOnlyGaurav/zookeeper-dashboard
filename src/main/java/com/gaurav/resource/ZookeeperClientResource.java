package com.gaurav.resource;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.dropwizard.logback.shaded.guava.base.Strings;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;

@Path("/zookeeper/clients/v1")
@Slf4j
public class ZookeeperClientResource {

    private final Map<String, CuratorFramework> clients;
    private final Map<String, List<String>> zookeeperClusterMap;
    private final int version;
    private final Cache<String, List<String>> clientsCache;
    private final Cache<String, Map<String, Object>> nodesCache;

    public ZookeeperClientResource(Map<String, CuratorFramework> clients,
                                   Map<String, List<String>> zookeeperClusterMap,
                                   int version) {
        this.clients = clients;
        this.zookeeperClusterMap = zookeeperClusterMap;
        this.version = version;
        this.clientsCache = Caffeine.newBuilder()
                .expireAfterWrite(10, java.util.concurrent.TimeUnit.MINUTES)
                .build();
        this.nodesCache = Caffeine.newBuilder()
                .expireAfterWrite(10, java.util.concurrent.TimeUnit.MINUTES)
                .build();
    }

    @GET
    @Path("/connected_clients")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getConnectedClients(@QueryParam("cluster") String cluster,
                                        @QueryParam("node") String node) {
        Map<String, Object> result = new HashMap<>();
        CuratorFramework client = clients.get(cluster);
        if (client == null) {
            result.put("error", "Cluster not found: " + cluster);
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(result)
                    .build();
        }
        if (Strings.isNullOrEmpty(node)) {
            result.put("error", "Invalid node");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(result)
                    .build();
        }

        // Check cache first
        List<String> cachedClients = clientsCache.getIfPresent(node);
        if (cachedClients != null) {
            result.put("clients", cachedClients);
            return Response.ok(result)
                    .build();
        }

        String host = node;
        if (node.contains(":")) {
            host = node.split(":")[0]; // In case node is provided as host:port, we take only host part
        }

        try (Socket socket = new Socket(host, 2181); BufferedReader reader = new BufferedReader(
                new InputStreamReader(socket.getInputStream()));) {
            socket.getOutputStream()
                    .write("stat\n".getBytes());
            socket.getOutputStream()
                    .flush();
            String line;
            boolean clientsSection = false;
            Set<String> hostnames = new HashSet<>();
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("Clients:")) {
                    clientsSection = true;
                    continue;
                }
                if (clientsSection) {
                    if (line.trim()
                            .isEmpty()) {
                        break;
                    }
                    String clientIp = line.split(":")[0].replace("/", "")
                            .trim(); // Remove leading '/'
                    try {
                        String hostname = InetAddress.getByName(clientIp)
                                .getHostName();
                        hostnames.add(hostname);
                    } catch (Exception ex) {
                        log.error("Failed to resolve hostname for client IP: {}", clientIp, ex);
                        hostnames.add(clientIp); // Fallback to IP if resolution fails
                    }
                }
            }
            List<String> clientsList = new ArrayList<>(hostnames);
            clientsCache.put(node, clientsList); // Cache the result
            result.put("clients", clientsList);
            return Response.ok(result)
                    .build();
        } catch (Exception e) {
            log.error("Error occurred while fetching connected clients: {}", e.getMessage(), e);
            result.put("error", e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(result)
                    .build();
        }
    }

    private void updateEnsembleAndObservers(CuratorFramework client,
                                            List<Map<String, String>> ensemble,
                                            List<Map<String, String>> observers) {
        byte[] configData = null;
        try {
            configData = client.getData()
                    .forPath("/zookeeper/config");
        } catch (Exception e) {
            log.error("Error occurred while processing Zookeeper config: {}", e.getMessage(), e);
            return;
        }
        String configStr = new String(configData);
        for (String line : configStr.split("\n")) {
            line = line.trim();
            if (line.startsWith("server.") || line.startsWith("observer.")) {
                String[] parts = line.split("=");
                String hostPort = parts.length > 1
                                  ? parts[1].split(":")[0]
                                  : "";
                String dns = hostPort;
                try {
                    dns = InetAddress.getByName(hostPort)
                            .getHostName();
                } catch (Exception ex) {
                    // fallback to IP
                }
                Map<String, String> nodeInfo = new HashMap<>();
                nodeInfo.put("host", hostPort);
                nodeInfo.put("dns", dns);
                if (!line.endsWith("observer")) {
                    nodeInfo.put("type", "ensemble");
                    ensemble.add(nodeInfo);
                } else {
                    nodeInfo.put("type", "observer");
                    observers.add(nodeInfo);
                }
            }
        }
    }

    @GET
    @Path("/cluster_nodes")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getClusterNodes(@QueryParam("cluster") String cluster) {
        Map<String, Object> cachedNodes = nodesCache.getIfPresent(cluster);
        if (cachedNodes != null) {
            return Response.ok(cachedNodes)
                    .build();
        }

        Map<String, Object> result = new HashMap<>();
        CuratorFramework client = clients.get(cluster);
        if (client == null) {
            result.put("error", "Cluster not found: " + cluster);
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(result)
                    .build();
        }
        try {
            List<Map<String, String>> ensemble = new ArrayList<>();
            List<Map<String, String>> observers = new ArrayList<>();
            if (version > 0) {
                updateEnsembleAndObservers(client, ensemble, observers);
            } else {
                log.info("Using socket method to fetch cluster nodes");
                // Fallback for older Zookeeper servers
                String statCmd = "stat";

                for (String host : zookeeperClusterMap.get(cluster)) {
                    try (Socket socket = new Socket(host, 2181); BufferedReader reader = new BufferedReader(
                            new InputStreamReader(socket.getInputStream()))) {
                        socket.getOutputStream()
                                .write((statCmd + "\n").getBytes());
                        socket.getOutputStream()
                                .flush();
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.startsWith("Mode:")) {
                                Map<String, String> nodeInfo = new HashMap<>();
                                nodeInfo.put("host", host);
                                nodeInfo.put("dns", InetAddress.getByName(host)
                                        .getHostName());
                                if (line.contains("observer")) {
                                    nodeInfo.put("type", "observer");
                                    observers.add(nodeInfo);
                                    break;
                                } else {
                                    nodeInfo.put("type", "ensemble");
                                    ensemble.add(nodeInfo);
                                }
                                break;
                            }
                        }
                    } catch (Exception ex) {
                        log.error("Failed to fetch cluster nodes: {}", host);
                    }
                }
            }

            result.put("ensemble", ensemble);
            result.put("observers", observers);
            nodesCache.put(cluster, result); // Cache the result
            return Response.ok(result)
                    .build();
        } catch (Exception e) {
            result.put("error", e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(result)
                    .build();
        }
    }

}
