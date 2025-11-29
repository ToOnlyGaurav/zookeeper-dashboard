# Zookeeper Dashboard

A modern web-based dashboard for managing and monitoring Apache Zookeeper clusters built with Dropwizard 5.

## Overview

Zookeeper Dashboard is a lightweight, user-friendly web application that provides a visual interface for interacting with Apache Zookeeper clusters. It allows you to browse znodes, view data, monitor connected clients, and manage multiple Zookeeper clusters from a single interface.

## Features

### 🗂️ Path Navigation & Data Browser
- **Interactive Znode Browser**: Browse the Zookeeper hierarchy with an intuitive grid-based UI
- **Real-time Data Display**: View znode data and metadata instantly
- **Path Navigation**: Navigate through parent and child znodes with click-through breadcrumbs
- **Up Navigation**: Easily move up the directory tree with a dedicated "Up" button

### 🌐 Multi-Cluster Support
- **Cluster Management**: Configure and manage multiple Zookeeper clusters from a single dashboard
- **Dynamic Cluster Selection**: Switch between clusters using a dropdown selector
- **Cluster Discovery**: Automatically populate available clusters from configuration

### 📊 Node Monitoring
- **Ensemble & Observer Nodes**: View all ensemble and observer nodes in the cluster
- **DNS Resolution**: Automatically resolve node IPs to hostnames for better readability
- **Node Health**: Monitor node status and configuration details
- **Backward Compatibility**: Supports both modern (3.5+) and legacy Zookeeper versions

### 👥 Connected Clients Tracking
- **Real-time Client List**: View all clients connected to specific Zookeeper nodes
- **DNS Resolution**: Automatically resolve client IPs to hostnames
- **Per-Node Monitoring**: Click on any ensemble or observer node to see its connected clients
- **Hostname Display**: Clean, readable hostname display instead of raw IP addresses

### ⚡ Performance Optimizations
- **Caffeine Caching**: 10-minute cache for cluster nodes and connected clients data
- **Reduced API Calls**: Minimizes redundant queries to Zookeeper
- **Fast Response Times**: Cached data ensures quick UI updates

### 🎨 User Interface
- **Responsive Design**: Works seamlessly on desktop and tablet devices
- **Professional Grid Layout**: Clean, card-based display for znodes
- **Alternating Colors**: Easy-to-scan visual hierarchy
- **Interactive Elements**: Hover effects and clickable cards for better UX
- **Navigation Links**: Quick navigation between Console and Connected Clients views

## Architecture

### Tech Stack
- **Backend**: Dropwizard 5.0 (Jersey, Jackson, Jetty)
- **Zookeeper Client**: Apache Curator 5.5.0
- **Caching**: Caffeine Cache
- **Frontend**: Vanilla JavaScript, HTML5, CSS3
- **Build Tool**: Maven

### Project Structure
```
zookeeper-dashboard/
├── src/main/java/com/gaurav/
│   ├── App.java                          # Main Dropwizard application
│   ├── AppConfiguration.java             # Configuration class
│   ├── config/
│   │   └── ZookeeperConfig.java         # Zookeeper cluster configuration
│   ├── managed/
│   │   └── ZookeeperClientManaged.java  # Lifecycle-managed Curator clients
│   └── resource/
│       ├── ZookeeperPathResource.java    # Path traversal endpoints
│       ├── ZookeeperClientResource.java  # Client & node monitoring endpoints
│       └── ZookeeperClusterResource.java # Cluster management endpoints
├── src/main/resources/
│   ├── assets/
│   │   ├── console.html                 # Main znode browser UI
│   │   ├── console.js                   # Console JavaScript
│   │   ├── connectedClients.html        # Connected clients UI
│   │   └── connectedClients.js          # Connected clients JavaScript
│   └── config/
│       └── server.yml                   # Dropwizard configuration
└── pom.xml                              # Maven dependencies
```

## API Endpoints

### Cluster Management
- `GET /zookeeper/cluster/clusters` - Get all configured clusters

### Path Navigation
- `GET /zookeeper/path/v1/list?cluster={name}&path={path}` - List znodes and data at a path

### Node Monitoring
- `GET /zookeeper/clients/v1/cluster_nodes?cluster={name}` - Get ensemble and observer nodes

### Connected Clients
- `GET /zookeeper/clients/v1/connected_clients?cluster={name}&node={host}` - Get clients connected to a node

## Configuration

### server.yml
```yaml
zookeepers:
  - name: "local"
    connectString: "localhost:2181"
    sessionTimeoutMs: 15000
    connectionTimeoutMs: 10000
    version: 3  # Zookeeper version (3 for 3.4.x, 5 for 3.5+)

  - name: "prod"
    connectString: "zk1.example.com:2181,zk2.example.com:2181,zk3.example.com:2181"
    sessionTimeoutMs: 15000
    connectionTimeoutMs: 10000
    version: 5

server:
  applicationConnectors:
    - type: http
      port: 8080
  adminConnectors:
    - type: http
      port: 8081

logging:
  level: INFO
  loggers:
    com.gaurav: DEBUG
```

## Getting Started

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- Apache Zookeeper cluster (3.4.x or 3.5+)

### Build
```bash
mvn clean package
```

### Run
```bash
java -jar target/zookeeper-dashboard-1.0-SNAPSHOT.jar server config/server.yml
```

### Access
- **Zookeeper Console**: http://localhost:8080/assets/console.html
- **Connected Clients**: http://localhost:8080/assets/connectedClients.html
- **Admin Console**: http://localhost:8081/

## Usage

### Browsing Znodes
1. Open http://localhost:8080/assets/console.html
2. Select a cluster from the dropdown
3. Navigate through znodes by clicking on child cards
4. Use the "Up" button to move to parent nodes
5. View znode data and children in real-time

### Monitoring Connected Clients
1. Open http://localhost:8080/assets/connectedClients.html
2. Select a cluster from the dropdown
3. Click on any ensemble or observer node button
4. View all clients connected to that node with resolved hostnames

### Switching Between Views
- Click "Go to Connected Clients" in the Console view
- Click "Go to Console" in the Connected Clients view

## Features in Detail

### Backward Compatibility
The console automatically detects Zookeeper version and adapts:
- **Zookeeper 3.5+**: Uses `/zookeeper/config` for dynamic configuration
- **Zookeeper 3.4.x**: Falls back to `stat` command-based node discovery

### Caching Strategy
- **Node Cache**: 10-minute TTL for cluster node information
- **Client Cache**: 10-minute TTL for connected client lists
- Automatic cache invalidation and refresh on expiry

### Error Handling
- Comprehensive error logging with Lombok SLF4J
- User-friendly error messages in UI
- Graceful fallbacks for unavailable endpoints

## Development

### Adding a New Cluster
Edit `config/server.yml` and add a new entry under `zookeepers`:
```yaml
zookeepers:
  - name: "new-cluster"
    connectString: "host1:2181,host2:2181"
    sessionTimeoutMs: 15000
    connectionTimeoutMs: 10000
    version: 5
```

### Extending the API
1. Create a new resource class in `com.gaurav.resource`
2. Register it in `ZookeeperClientManaged.java`
3. Add it to `App.java` in the `run()` method

## Troubleshooting

### Cannot connect to Zookeeper
- Verify `connectString` in `server.yml`
- Check network connectivity to Zookeeper hosts
- Ensure Zookeeper is running and accessible

### Nodes not displaying
- Check Zookeeper version in configuration
- Verify user has read permissions on znodes
- Check application logs for connection errors

### Connected clients not showing
- Ensure the node is reachable on port 2181
- Verify 4-letter word commands are enabled in Zookeeper
- Check firewall rules between console and Zookeeper nodes

## Contributing
Contributions are welcome! Please follow these guidelines:
1. Fork the repository
2. Create a feature branch
3. Write tests for new features
4. Submit a pull request

## License
This project is licensed under the Apache License 2.0.

## Support
For issues and questions:
- Create an issue in the GitHub repository
- Check the logs at `logs/application.log`

## Roadmap
- [ ] Authentication and authorization
- [ ] Create/Update/Delete znode operations
- [ ] ACL management
- [ ] Metrics and monitoring dashboard
- [ ] Export/Import znode data
- [ ] WebSocket support for real-time updates
- [ ] Search functionality across znodes

## Acknowledgments
- Built with [Dropwizard](https://www.dropwizard.io/)
- Uses [Apache Curator](https://curator.apache.org/) for Zookeeper client
- Caching powered by [Caffeine](https://github.com/ben-manes/caffeine)

