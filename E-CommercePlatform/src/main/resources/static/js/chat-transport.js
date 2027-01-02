// Spring's SockJS endpoint also accepts raw WebSocket frames at /websocket.
// Load the legacy transports only when a direct connection cannot be established.
window.chatTransport = (() => {
    let fallback = false
    return {
        async open() {
            if (window.WebSocket && !fallback) {
                const url = new URL('/ws-chat/websocket', location.href)
                url.protocol = location.protocol === 'https:' ? 'wss:' : 'ws:'
                return new WebSocket(url)
            }
            if (!window.SockJS) await new Promise((resolve, reject) => {
                const script = document.createElement('script')
                script.src = 'https://cdnjs.cloudflare.com/ajax/libs/sockjs-client/1.6.1/sockjs.min.js'
                script.onload = resolve
                script.onerror = reject
                document.head.append(script)
            })
            return new SockJS('/ws-chat')
        },
        ready() { fallback = false },
        retry() { fallback = true }
    }
})()
