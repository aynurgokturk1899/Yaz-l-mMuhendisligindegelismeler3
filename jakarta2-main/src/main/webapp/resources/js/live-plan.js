(() => {
    const url = new URL(document.getElementById('planEndpoint').dataset.url, location.href);
    url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
    let socket, timer, retry, fallback;
    function refresh() {
        clearTimeout(timer);
        timer = setTimeout(() => refreshPatientPlan(), 120);
    }
    function connect() {
        clearTimeout(retry);
        socket = new WebSocket(url);
        socket.onmessage = ({data}) => {
            clearInterval(fallback);
            fallback = null;
            const target = document.getElementById('liveSchedule');
            if (!target || (data === 'meal' && target.classList.contains('medication-only')) ||
                (data === 'medication' && target.classList.contains('meal-only'))) return;
            refresh();
        };
        socket.onclose = event => {
            if (event.code === 1008) {
                refresh();
                return;
            }
            retry = setTimeout(connect, 4000);
            if (!fallback) fallback = setInterval(() => {
                if (!document.hidden) refresh();
            }, 10000);
        };
        socket.onopen = () => socket.send(document.getElementById("planEndpoint").dataset.key);
    }
    document.addEventListener('visibilitychange', () => {
        if (!document.hidden) refresh();
    });
    window.addEventListener('pagehide', () => {
        clearTimeout(retry);
        clearInterval(fallback);
        fallback = null;
        socket.onclose = null;
        socket.close();
    });
    window.addEventListener('pageshow', e => { if (e.persisted) connect(); });
    connect();
})();
