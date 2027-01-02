const support = (() => {
    const by = id => document.getElementById(id)
    function node(tag, text, cls) {
        const el = document.createElement(tag)
        if (text != null) el.textContent = text
        if (cls) el.className = cls
        return el
    }
    function button(label, fn, cls) {
        const btn = node('button', label, cls)
        btn.type = 'button'
        btn.onclick = async () => {
            btn.disabled = true
            try { await fn() } finally { btn.disabled = false }
        }
        return btn
    }
    function notice(text, error = false) {
        const el = by('notice')
        el.textContent = text
        el.classList.toggle('bad',error)
    }
    async function api(url, fields) {
        const opts = {headers:{Accept:'application/json'}}
        if (fields) {
            opts.method = 'POST'
            opts.headers['X-CSRF-TOKEN'] = document.querySelector('meta[name="_csrf"]').content
            opts.body = new URLSearchParams(fields)
        }
        const res = await fetch(url,opts)
        const data = await res.text()
        const json = data && res.headers.get('content-type')?.includes('json') ? JSON.parse(data) : null
        if (!res.ok || res.redirected) throw Error(json?.error || (res.status === 403 || res.status === 401 ?
            'Phiên đã hết hạn hoặc bạn không có quyền. Hãy đăng nhập lại.' : 'Không thể hoàn tất thao tác. Vui lòng thử lại.'))
        return json
    }
    const time = value => value ? new Date(value).toLocaleString('vi-VN',{dateStyle:'short',timeStyle:'short'}) : '—'
    window.addEventListener('unhandledrejection', e => {
        notice(e.reason.message || 'Không thể kết nối', true)
        e.preventDefault()
    })
    return {by,node,button,notice,api,time}
})()
