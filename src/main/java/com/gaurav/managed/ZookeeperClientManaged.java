package com.gaurav.managed;

import com.gaurav.config.ZookeeperConfig;
import com.gaurav.resource.ZookeeperClientResource;
import com.gaurav.resource.ZookeeperClusterResource;
import com.gaurav.resource.ZookeeperPathResource;
import io.dropwizard.lifecycle.Managed;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.Getter;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoffRetry;

@Getter
public class ZookeeperClientManaged implements Managed {

    private final Map<String, CuratorFramework> clients;
    private final List<ZookeeperConfig> zookeeperConfigs;

    public ZookeeperClientManaged(List<ZookeeperConfig> zookeeperConfigs) {
        this.zookeeperConfigs = zookeeperConfigs;
        this.clients = new HashMap<>();
        for (ZookeeperConfig zkConfig : zookeeperConfigs) {
            CuratorFramework client = CuratorFrameworkFactory.newClient(zkConfig.getConnectString(),
                    zkConfig.getSessionTimeoutMs(), zkConfig.getConnectionTimeoutMs(),
                    new ExponentialBackoffRetry(1000, 3));
            client.start();
            clients.put(zkConfig.getName(), client);
        }
    }

    public ZookeeperPathResource createPathResource() {
        return new ZookeeperPathResource(this.clients);
    }

    public ZookeeperClientResource createClientResource() {
        int version = zookeeperConfigs.stream()
                .mapToInt(ZookeeperConfig::getVersion)
                .max()
                .orElse(0);
        Map<String, List<String>> clusterToZKNodeMap = zookeeperConfigs.stream()
                .collect(Collectors.toMap(ZookeeperConfig::getName, cfg -> {
                    String conn = cfg.getConnectString();
                    if (conn == null || conn.isBlank()) {
                        return java.util.Collections.emptyList();
                    }
                    return java.util.Arrays.stream(conn.split(","))
                            .map(hp -> {
                                int colonIdx = hp.indexOf(':');
                                return colonIdx > -1
                                       ? hp.substring(0, colonIdx)
                                               .trim()
                                       : hp.trim();
                            })
                            .filter(s -> !s.isEmpty())
                            .collect(java.util.stream.Collectors.toList());
                }));
        return new ZookeeperClientResource(this.clients, clusterToZKNodeMap, version);
    }

    public ZookeeperClusterResource createClusterResrouce() {
        return new ZookeeperClusterResource(this.clients);
    }
}
