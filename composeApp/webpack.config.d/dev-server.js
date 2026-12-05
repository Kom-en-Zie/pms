// Applied by the Kotlin Gradle plugin on top of the generated webpack config.
// Only affects `wasmJsBrowserDevelopmentRun` / `wasmJsBrowserRun` (the dev server).
//
// Runs the web dev server on 8081 so it does not clash with `quarkusDev` on 8080, and forwards
// /api to the backend, which mirrors the nginx setup in Docker (same origin, no CORS).
// `ws: true` also forwards the live-update WebSocket (/api/live).
//
// Other devices on the local network (a phone on the same Wi-Fi) can use the app too: the dev
// server listens on every network interface (webpack's default), and accepts this computer's IP
// addresses and its `.local` name. Other host names stay blocked against DNS rebinding.
// The backend itself stays on localhost; other devices only reach it through this proxy.
if (config.devServer) {
    const port = 8081;
    // Quarkus dev mode only accepts localhost host names (its own DNS rebinding protection), so the
    // proxy presents every request as one made on this computer.
    const backendHost = `localhost:${port}`;

    config.devServer.port = port;
    config.devServer.historyApiFallback = true;
    config.devServer.allowedHosts = [".local"];
    config.devServer.proxy = [
        {
            context: ["/api"],
            target: "http://localhost:8080",
            ws: true,
            headers: { host: backendHost },
            on: {
                // The backend accepts a WebSocket only when its Origin matches the Host. For a page
                // from this server, move the Origin along with the Host; any other Origin is passed
                // on as is, and refused.
                proxyReqWs: (proxyReq, req) => {
                    let originHost = null;
                    try {
                        originHost = new URL(req.headers.origin).host;
                    } catch (e) {
                        // No or no valid Origin: leave it to the backend.
                    }
                    if (originHost !== null && originHost === req.headers.host) {
                        proxyReq.setHeader("origin", `http://${backendHost}`);
                    }
                },
            },
        },
    ];
}
