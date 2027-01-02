;(() => {
    const {by,node,button,time,notice,api}=support
    const staff=location.pathname.startsWith('/staff/')
    const base=staff?'/staff/inbox':'/admin/messages/inbox'
    const labels={OPEN:'Đang chờ',IN_PROGRESS:'Đang hỗ trợ',CLOSED:'Đã hoàn thành'}
    let data, selected, sequence=0
    const current=()=>data?.items.find(c=>c.id===selected)
    const input=by('messageInput')
    function choose(id) {
        if (selected!==id) {
            input.value=''
            by('chatContainer').replaceChildren()
            selected=id
        }
        render()
        view(++sequence)
    }
    function render() {
        const list=by('threads')
        list.replaceChildren()
        const term=by('search').value.trim().toLowerCase()
        for(const c of data.items) {
            if(by('state').value && c.status!==by('state').value)continue
            const name=c.customer_name || 'Khách #'+c.id
            if(!(name+' #'+c.id).toLowerCase().includes(term))continue
            const item=button('',()=>choose(c.id),'user-item'+(selected===c.id?' selected':''))
            item.append(node('span',c.customer_name?.slice(0,1)||'#','avatar'),node('b',name),
                node('small',labels[c.status]+(c.unread?' · '+c.unread+' chưa đọc':'')),
                node('small',time(c.updated_at)))
            if(c.preview)item.append(node('small',c.preview))
            if(c.transfer_note)item.append(node('span','Yêu cầu chuyển','badgeText'))
            list.append(item)
        }
        if(!list.childElementCount)list.textContent='Không có hội thoại phù hợp.'
        if(!staff)return
        by('agent').textContent=data.name
        const total=state=>data.items.filter(c=>c.status===state).length
        const unread=data.items.reduce((n,c)=>n+(c.status==='IN_PROGRESS'?c.unread:0),0)
        by('counts').textContent=total('OPEN')+' đang chờ · '+unread+' tin chưa đọc'
        by('metrics').replaceChildren()
        for(const [label,value] of Object.entries({'Đang phụ trách':total('IN_PROGRESS'),'Lượt hoàn thành':data.completed,
                'Tin chưa đọc':unread,'Chờ tiếp nhận':total('OPEN')})) {
            const card=node('article',label)
            card.append(node('h2',value))
            by('metrics').append(card)
        }
    }
    async function refresh() {
        const token=++sequence
        try {
            const result=await api(base)
            if(token!==sequence)return
            data=result
            render()
            await view(token)
        } catch(e) {
            if(token!==sequence)return
            by('threads').replaceChildren()
            by('chatContainer').replaceChildren()
            by('composer').hidden=true
            by('details').replaceChildren()
            by('controls').replaceChildren()
            by('contact').textContent='Không thể tải hội thoại'
            notice(e.message,true)
        }
    }
    async function change(action,fields={}) {
        const id=selected
        try {
            await api(base+'/'+id+'/'+action,fields)
            if(id===selected && action==='reply')input.value=''
            if(action==='claim'||action==='assign')by('state').value=''
            notice('Đã cập nhật hội thoại #'+id)
        } finally {await refresh()}
    }
    async function view(token) {
        const c=current(), box=by('chatContainer'), controls=by('controls'), details=by('details')
        const previous=controls.querySelector('select')
        const chosen=previous?.dataset.thread===String(c?.id)?previous.value:null
        controls.replaceChildren()
        details.replaceChildren()
        by('composer').hidden=true
        by('contact').textContent=c?.customer_name || (c?'Hội thoại #'+c.id:'Chọn một hội thoại')
        if(!c) {
            selected=null
            input.value=''
            box.textContent='Chọn hội thoại trong danh sách.'
            return
        }
        for(const [key,value] of Object.entries({'Mã hội thoại':'#'+c.id,'Trạng thái':labels[c.status],
                'Phụ trách':c.owner_name||'Chưa tiếp nhận','Bắt đầu':time(c.started_at),'Đề nghị chuyển':c.transfer_note})) {
            if(value)details.append(node('small',key),node('p',value))
        }
        const open=c.status==='OPEN', closed=c.status==='CLOSED'
        if(!closed) {
            if(open||!staff)controls.append(button(open?'Tiếp nhận':'Tiếp quản',()=>change('claim'),'primary'))
            if(!open) controls.append(button('Kết thúc',()=>{if(confirm('Hoàn thành hội thoại?'))return change('close')}))
            if(!staff && data.staff.length) {
                const select=node('select')
                select.ariaLabel='Nhân viên phụ trách'
                for(const p of data.staff)select.add(new Option(p.full_name+' · NV-'+p.id,p.id))
                select.dataset.thread=String(c.id)
                if(chosen && data.staff.some(p=>String(p.id)===chosen))select.value=chosen
                controls.append(select,button('Phân công',()=>change('assign',{target:select.value})))
            }
            if(staff&&!open)controls.append(button('Yêu cầu chuyển',()=>{
                const body=prompt('Gửi Admin lý do và người muốn chuyển đến (tối đa 250 ký tự)')
                if(body?.trim())return change('request',{body})
            }))
        }
        if(staff&&open) {
            box.textContent='Tiếp nhận để xem nội dung khách hàng.'
            return
        }
        if(staff&&by('mail').hidden)return
        if(!box.childElementCount)box.textContent='Đang tải…'
        const messages=await api(base+'/'+c.id+'/read',{})
        if(token!==sequence)return
        const bottom=box.scrollHeight-box.scrollTop-box.clientHeight<70 || !box.childElementCount
        box.replaceChildren()
        for(const m of messages) {
            const bubble=node('div',m.content,'bubble'+(m.type?' reply':''))
            bubble.append(node('small',m.full_name+' · '+time(m.created_at)))
            box.append(bubble)
        }
        if(!messages.length)box.textContent='Chưa có tin nhắn.'
        if(bottom)requestAnimationFrame(()=>{box.scrollTop=box.scrollHeight})
        by('composer').hidden=closed
    }
    by('composer').onsubmit=async e=>{
        e.preventDefault()
        if(!input.value.trim()||by('btnSendMessage').disabled)return
        by('btnSendMessage').disabled=true
        try {await change('reply',{body:input.value})} finally {by('btnSendMessage').disabled=false}
    }
    input.onkeydown=e=>{
        if(e.key==='Enter'&&!e.shiftKey&&!e.isComposing){e.preventDefault();by('composer').requestSubmit()}
    }
    by('search').oninput=()=>{if(data)render()}
    by('state').onchange=()=>{if(data)choose(null)}
    async function connect() {
        if(!window.Stomp) {
            by('signal').textContent='Đồng bộ định kỳ'
            return
        }
        let client
        try {client=Stomp.over(await chatTransport.open())}
        catch {by('signal').textContent='Đồng bộ định kỳ';setTimeout(connect,5000);return}
        client.debug=null
        client.connect({},()=>{
            chatTransport.ready()
            by('signal').textContent='● Trực tuyến'
            client.subscribe('/topic/support',refresh)
            refresh()
        },()=>{
            chatTransport.retry()
            by('signal').textContent='Đang kết nối lại…'
            refresh()
            setTimeout(connect,5000)
        })
    }
    refresh()
    connect()
    setInterval(()=>{if(!document.hidden)refresh()},15000)
    document.addEventListener('visibilitychange',()=>{if(!document.hidden)refresh()})
    if(!staff)return
    const toggle=by('navToggle')
    toggle.onclick=()=>toggle.setAttribute('aria-expanded',String(toggle.getAttribute('aria-expanded')!=='true'))
    const mail=document.querySelector('[data-view="mail"]')
    for(const btn of document.querySelectorAll('[data-view]'))btn.onclick=()=>{
        toggle.setAttribute('aria-expanded','false')
        document.querySelector('main').scrollTop=0
        for(const id of ['overview','mail','catalog','account'])by(id).hidden=btn.dataset.view!==id
        for(const b of document.querySelectorAll('[data-view]'))b.classList.toggle('selected',b===btn)
        if(btn.dataset.view==='catalog')products()
        else if(btn.dataset.view==='mail'){
            by('state').value=btn.dataset.status||''
            if(btn.dataset.status){selected=null;input.value=''}
            refresh()
        }
    }
    by('password').onsubmit=async e=>{
        e.preventDefault()
        await api('/staff/password',new FormData(e.target))
        location.href='/auth/login'
    }
    by('lookup').onsubmit=e=>{e.preventDefault();products()}
    by('category').onchange=products
    let searchId=0
    async function products() {
        const token=++searchId, list=by('products'), category=by('category')
        list.textContent='Đang tìm…'
        const result=await api('/staff/products?'+new URLSearchParams({q:by('keyword').value,category:category.value}))
        if(token!==searchId)return
        if(category.options.length===1)for(const c of result.categories)category.add(new Option(c.name,c.id))
        list.textContent=result.products.length?'':'Không có sản phẩm phù hợp.'
        for(const p of result.products) {
            const card=node('article'), specs=node('div'), actions=node('div','','rowline')
            const link=location.origin+'/products/'+p.id
            actions.append(button('Thông số',async()=>{
                const rows=await api('/staff/products/'+p.id)
                specs.textContent=rows.length?'':'Chưa có thông số.'
                for(const s of rows)specs.append(node('p',s.spec_name+' · '+s.spec_value+' '+(s.spec_unit||'')))
            }),button('Sao chép',async()=>{await navigator.clipboard.writeText(link);notice('Đã sao chép liên kết.')}),button('Chèn vào chat',()=>{
                if(current()?.status!=='IN_PROGRESS')return notice('Hãy chọn hội thoại đang xử lý trước.',true)
                input.value+=(input.value?'\n':'')+p.name+' '+link
                mail.click()
            }))
            card.append(node('small',p.brand+' · '+(p.stock_quantity?'Còn '+p.stock_quantity:'Hết hàng'),'badgeText'),
                node('h3',p.name),node('b',p.price.toLocaleString('vi-VN')+' ₫'),node('p',p.short_specs),actions,specs)
            list.append(card)
        }
    }
})()
