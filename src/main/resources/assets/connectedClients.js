function populateClusters() {
    fetch('/zookeeper/cluster/v1/clusters')
        .then(r => r.json())
        .then(clusters => {
            const select = document.getElementById('cluster');
            select.innerHTML = '';
            clusters.forEach(cluster => {
                const opt = document.createElement('option');
                opt.value = cluster;
                opt.textContent = cluster;
                select.appendChild(opt);
            });
            if (clusters.length > 0) {
                select.value = clusters[0];
                showNodes(select.value);
            }
            select.onchange = function() {
                const clusterValue = document.getElementById('cluster').value;
                showNodes(clusterValue);
            };
        });
}

function showNodes(cluster) {
    fetch(`/zookeeper/clients/v1/cluster_nodes?cluster=${encodeURIComponent(cluster)}`)
        .then(r => r.json())
        .then(data => {
            const nodesDiv = document.getElementById('nodes');
            if (data.error) {
                nodesDiv.innerHTML = `<div style='color:red'>${data.error}</div>`;
                return;
            }
            let html = '<div style="margin-bottom:8px;"><b>Ensemble Nodes:</b></div>';
            if (data.ensemble && data.ensemble.length) {
                html += '<div class="node-list">' + data.ensemble.map(e => {
                    return `<button class="node-badge ensemble-badge" onclick="showClients('${cluster}', '${e.host}')">
                        <div style='font-weight:600;'>${e.dns}</div>
                    </button>`;
                }).join('') + '</div>';
            } else {
                html += '<div style="color:#888;margin-bottom:12px;">(none)</div>';
            }
            html += '<div style="margin-bottom:8px;"><b>Observer Nodes:</b></div>';
            if (data.observers && data.observers.length) {
                html += '<div class="node-list">' + data.observers.map(o => {
                    return `<button class="node-badge observer-badge" onclick="showClients('${cluster}', '${o.host}')">
                        <div style='font-weight:600;'>${o.dns}</div>
                    </button>`;
                }).join('') + '</div>';
            } else {
                html += '<div style="color:#888;">(none)</div>';
            }
            nodesDiv.innerHTML = html;
        });
}

function showClients(cluster, node) {
    const clientsDiv = document.getElementById('clients');
    clientsDiv.innerHTML = '<div>Loading clients...</div>';
    fetch(`/zookeeper/clients/v1/connected_clients?cluster=${encodeURIComponent(cluster)}&node=${encodeURIComponent(node)}`)
        .then(response => response.json())
        .then(data => {
            if (data.error) {
                clientsDiv.innerHTML = `<div style='color:red;'>Error: ${data.error}</div>`;
                return;
            }

            if (data.clients && data.clients.length > 0) {
                const clientsList = data.clients.map(client => `<li>${client}</li>`).join('');
                clientsDiv.innerHTML = `<div><b>Connected Clients:</b></div><ul>${clientsList}</ul>`;
            } else {
                clientsDiv.innerHTML = '<div>No connected clients found.</div>';
            }
        })
        .catch(error => {
            clientsDiv.innerHTML = `<div style='color:red;'>Error fetching clients: ${error.message}</div>`;
        });
}

window.onload = function() { populateClusters(); };
