package com.gaurav.resource;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;

@Path("/zookeeper/cluster/v1")
@Slf4j
public class ZookeeperClusterResource {

    private final Map<String, CuratorFramework> clients;

    public ZookeeperClusterResource(Map<String, CuratorFramework> clients) {
        this.clients = clients;
    }

    @GET
    @Path("/clusters")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getClusters() {
        return Response.ok(clients.keySet())
                .build();
    }

}
