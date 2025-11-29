package com.gaurav;

import com.gaurav.config.AppConfiguration;
import com.gaurav.managed.ZookeeperClientManaged;
import io.dropwizard.assets.AssetsBundle;
import io.dropwizard.core.Application;
import io.dropwizard.core.setup.Bootstrap;
import io.dropwizard.core.setup.Environment;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class App extends Application<AppConfiguration> {

    public static void main(String[] args) throws Exception {
        log.info("Starting Zookeeper App");
        new App().run(args);
    }

    @Override
    public void initialize(Bootstrap<AppConfiguration> bootstrap) {
        bootstrap.addBundle(new AssetsBundle("/assets", "/assets", null, "assets"));

    }

    @Override
    public void run(AppConfiguration appConfiguration,
                    Environment environment) throws Exception {
        ZookeeperClientManaged clientManager = new ZookeeperClientManaged(appConfiguration.getZookeepers());

        environment.jersey().register(clientManager.createClusterResrouce());
        environment.jersey().register(clientManager.createPathResource());
        environment.jersey().register(clientManager.createClientResource());
    }
}
