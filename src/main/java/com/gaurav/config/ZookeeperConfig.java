package com.gaurav.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

@Data
public class ZookeeperConfig {

    @JsonProperty("name")
    @NotEmpty
    private String name;
    @JsonProperty("connectString")
    @NotEmpty
    private String connectString;
    @NotEmpty
    @JsonProperty("ensembles")
    List<String> ensembles;

    @NotEmpty
    @JsonProperty("observers")
    List<String> observers;

    @JsonProperty("sessionTimeoutMs")
    private int sessionTimeoutMs;
    @JsonProperty("connectionTimeoutMs")
    private int connectionTimeoutMs;

    @JsonProperty("version")
    private int version;
}

