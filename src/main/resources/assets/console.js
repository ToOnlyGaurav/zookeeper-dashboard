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
                loadPath('/', select.value);
            }
            select.onchange = function() {
                const clusterValue = document.getElementById('cluster').value;
                loadPath('/', clusterValue);
            };
        });
}

function loadPath(path, cluster) {
    path = path || document.getElementById('path').value;
    cluster = cluster || document.getElementById('cluster').value;
    fetch(`/zookeeper/path/v1/list?cluster=${encodeURIComponent(cluster)}&path=${encodeURIComponent(path)}`)
        .then(r => r.json())
        .then(data => {
            let html = `<h3>Path: ${data.path}</h3>`;
            if (data.error) {
                html += `<div style='color:red'>Error: ${data.error}</div>`;
            } else {
                html += `<div id='children'><b>Children:</b>`;
                if (data.children && data.children.length) {
                    html += `<div class='children-grid'>`;
                    html += data.children.map(c => `
                        <div class='child-card' onclick='navigateChild("${data.path}", "${c}")'>
                            <span>${c}</span>
                        </div>
                    `).join('');
                    html += `</div>`;
                } else {
                    html += '<div>(none)</div>';
                }
                html += `</div>`;
                html += `<div id='data'><b>Data:</b><br>${data.data ? data.data : '<i>(empty)</i>'}</div>`;
            }
            document.getElementById('result').innerHTML = html;
        });
}
function navigateChild(parent, child) {
    let newPath = parent;
    if (!newPath.endsWith('/')) newPath += '/';
    newPath += child;
    document.getElementById('path').value = newPath;
    loadPath(newPath);
}
window.onload = function() { populateClusters(); };
document.addEventListener('DOMContentLoaded', function() {
    var upBtn = document.getElementById('upBtn');
    upBtn.addEventListener('click', function() {
        var pathInput = document.getElementById('path');
        var currentPath = pathInput.value;
        // Compute parent path
        if (currentPath === '/' || currentPath === '') {
            // Already at root, do nothing
            return;
        }
        var parts = currentPath.split('/').filter(Boolean);
        parts.pop();
        var parentPath = '/' + parts.join('/');
        if (parentPath === '') parentPath = '/';
        pathInput.value = parentPath;
        loadPath(parentPath);
    });
});
window.setPathAndLoad = function(hostPort) {
    var pathInput = document.getElementById('path');
    pathInput.value = '/' + hostPort;
    loadPath('/' + hostPort);
}
