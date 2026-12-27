// Only for the local server. The website and Google do not allow every request from another website, so the app asks
// its own server (see BrowserHttpClient.kt), and this one passes the requests on.
if (config.devServer) {
    config.devServer.proxy = [
        {
            context: ["/app/data", "/wp-json", "/wp-content"],
            target: "https://www.berlin-vegan.de",
            changeOrigin: true,
        },
        {
            context: ["/calendars"],
            target: "https://calendar.google.com",
            changeOrigin: true,
            pathRewrite: (path) =>
                path.replace(/^\/calendars\/(.+)\.ics$/, "/calendar/ical/$1/public/basic.ics"),
        },
    ];
    config.devServer.open = false;
}
