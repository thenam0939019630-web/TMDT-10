;(() => {
    const {by,node,api,notice,time,button}=support
    const base='/admin/staff/api'
    let page=0, seq=0
    const dialog=by('editor'), form=by('fields')
    by('dismiss').onclick=()=>dialog.close()
    dialog.onclose=()=>form.replaceChildren()
    function edit(person,mode) {
        const reset=mode==='reset', history=mode==='history'
        by('title').textContent=history?'Lịch sử · '+person.full_name:reset?'Đặt lại mật khẩu':person?'Sửa nhân viên':'Thêm nhân viên'
        by('invalid').textContent=''
        by('history').replaceChildren()
        form.replaceChildren()
        dialog.showModal()
        if(history) return showHistory(person)
        function field(name,title,type='text',value='') {
            const label=node('label',title), input=node('input')
            Object.assign(input,{name,type,value,required:true,autocomplete:type==='password'?(name==='current'?'current-password':'new-password'):'off'})
            if(name==='password'||name==='next') input.minLength=12
            label.append(input)
            form.append(label)
        }
        if(reset) {
            form.append(node('p',person.full_name+' · '+person.email))
            field('current','Xác nhận mật khẩu Admin','password')
            field('next','Mật khẩu mới · từ 12 ký tự','password')
        } else {
            field('name','Họ và tên','text',person?.full_name)
            field('email','Email đăng nhập','email',person?.email)
            field('phone','Điện thoại','tel',person?.phone)
            if(!person) field('password','Mật khẩu · từ 12 ký tự','password')
        }
        const submit=node('button','Lưu','primary')
        form.append(submit)
        form.onsubmit=async e=>{
            e.preventDefault()
            submit.disabled=true
            const data=new FormData(form)
            if(person&&!reset) data.set('id',person.id)
            try {
                await api(reset?base+'/'+person.id+'/password':base+'/save',data)
                dialog.close()
                await load('Đã lưu thay đổi.')
            } catch(err) {by('invalid').textContent=err.message}
            finally {submit.disabled=false}
        }
    }
    async function showHistory(person) {
        const actions={LOCK:'Khóa',ASSIGN:'Phân công',REPLY:'Phản hồi',REQUEST:'Xin chuyển',CLOSE:'Hoàn thành',REOPEN:'Mở lại'}
        const box=by('history')
        box.textContent='Đang tải…'
        const rows=await api(base+'/'+person.id)
        box.textContent=rows.length?'':'Chưa có hoạt động.'
        for(const h of rows) box.append(node('p',time(h.created_at)+' · #'+h.conversation_id+' · '+actions[h.action_name]+
            ' · Người thực hiện #'+h.actor_id+' · '+(h.previous_id||'—')+' → '+(h.owner_id||'—')+' '+(h.note||'')))
    }
    async function load(msg='') {
        const token=++seq
        const data=await api(base+'?'+new URLSearchParams({page,q:by('query').value,state:by('filter').value}))
        if(token!==seq)return
        page=data.page
        const box=by('directory')
        box.replaceChildren()
        notice(msg || (data.total?'':'Không tìm thấy nhân viên.'))
        for(const p of data.items) {
            const card=node('article'), tools=node('div','','rowline')
            card.append(node('small','NV-'+p.id+' · '+(p.is_active?'Hoạt động':'Đã khóa'),'badgeText'),node('h3',p.full_name),
                node('p',p.email+' · '+p.phone),node('small','Ngày tạo '+time(p.created_at)),
                node('p',p.working+' đang hỗ trợ   /   '+p.completed+' lượt hoàn thành'))
            tools.append(button('Sửa',()=>edit(p)),button('Lịch sử',()=>edit(p,'history')),button('Đặt lại mật khẩu',()=>edit(p,'reset')),
                button(p.is_active?'Khóa':'Mở khóa',async()=>{
                    if(!confirm((p.is_active?'Khóa và trả hội thoại về hàng chờ của ':'Mở khóa ')+p.full_name+'?')) return
                    await api(base+'/'+p.id+'/active',{active:!p.is_active})
                    await load('Đã cập nhật trạng thái.')
                }))
            card.append(tools)
            box.append(card)
        }
        by('page').textContent='Trang '+(page+1)+' · '+data.total+' nhân viên'
        by('prev').disabled=!page
        by('next').disabled=(page+1)*10>=data.total
    }
    by('create').onclick=()=>edit()
    by('prev').onclick=()=>{page--;load()}
    by('next').onclick=()=>{page++;load()}
    by('filter').onchange=by('query').oninput=()=>{page=0;load()}
    load()
})()
