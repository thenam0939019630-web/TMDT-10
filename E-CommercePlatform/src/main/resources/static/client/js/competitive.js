(()=>{"use strict";document.querySelectorAll("[data-seconds]").forEach(el=>{
 const deadline=Date.now()+Math.max(0,Number(el.dataset.seconds)||0)*1000;
 const draw=()=>{let d=Math.max(0,Math.ceil((deadline-Date.now())/1000));el.textContent=d===0?"Đã hết giờ": [Math.floor(d/3600),Math.floor(d%3600/60),d%60].map(x=>String(x).padStart(2,"0")).join(":");};
 draw();setInterval(draw,1000);
});
document.querySelectorAll("[data-share]").forEach(el=>{el.value=location.href;});
document.querySelectorAll("[data-copy]").forEach(b=>b.addEventListener("click",async()=>{const el=document.getElementById(b.dataset.copy);if(!el)return;try{await navigator.clipboard.writeText(el.value||el.textContent);b.textContent="Đã sao chép";}catch(e){el.focus();if(el.select)el.select();b.textContent="Hãy sao chép thủ công";}}));
})();
