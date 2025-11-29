package com.gaurav.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.apache.curator.framework.CuratorFramework;

@Path("/zookeeper/path/v1")
@Slf4j
public class ZookeeperPathResource {

    private final Map<String, CuratorFramework> clients;

    public ZookeeperPathResource(Map<String, CuratorFramework> clients) {
        this.clients = clients;
    }

    @GET
    @Path("/list")
    @Produces(MediaType.APPLICATION_JSON)
    public Response list(@QueryParam("cluster") String cluster,
                         @QueryParam("path") String path) {
        if (path == null || path.isEmpty()) {
            path = "/";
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
            List<String> children = client.getChildren()
                    .forPath(path);
            result.put("children", children);
            byte[] data = client.getData()
                    .forPath(path);
            result.put("data", data != null
                               ? new String(data)
                               : "");
            result.put("path", path);
            return Response.ok(result)
                    .build();
        } catch (Exception e) {
            log.error("Error occurred: {}", e.getMessage(), e);
            result.put("error", e.getMessage());
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(result)
                    .build();
        }
    }
}
