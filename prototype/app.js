const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
function toast(s){let t=$('#toast');if(t){t.textContent=s;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1800)}}
const P = catalog.map(p=>[p.title,p.category,p.condition,p.price,p.originalPrice,p.seller,p.image]);
const specs = catalog.map(p=>[p.place,p.delivery,p.hours,p.views,'',p.description]);
function age(hours) {
  return hours < 24 ? hours + ' 小时前' : Math.floor(hours / 24) + ' 天前';
}
function saved() {
  try { return JSON.parse(localStorage.favs || '[]'); } catch { return []; }
}
function fav(i, button) {
  const ids = saved();
  const active = !ids.includes(i);
  localStorage.favs = JSON.stringify(active ? [...ids, i] : ids.filter(id => id !== i));
  button.setAttribute('aria-pressed', String(active));
  button.textContent = active ? '♥' : '♡';
  toast(active ? '已加入收藏' : '已取消收藏');
}
function picture(p, i) {
  return `<div class="product-image"><img alt="${p[0]}" src="${p[6]}" onerror="this.hidden=true"></div>`;
}
function saveButton(i) {
  const active = saved().includes(i);
  return `<button class="heart" aria-label="收藏商品" aria-pressed="${active}" onclick="fav(${i},this)">${active ? '♥' : '♡'}</button>`;
}
function priceLine(p) {
  const discount = Math.round((1 - p[3] / p[4]) * 100);
  return `¥${p[3]}<del class="old">¥${p[4]}</del><span class="discount" aria-label="降价${discount}%">−${discount}%</span>`;
}
function card(p,i) {
  const [place,method,hours] = specs[i];
  const url = 'detail.html?id=' + i;
  return `<article class="product-card"><div class="photo"><a href="${url}">${picture(p,i)}<span class="tag">${p[2]}</span></a>${saveButton(i)}</div>
  <div class="product-info"><div class="card-kicker">${p[1]}</div><h3 class="product-title"><a href="${url}">${p[0]}</a></h3>
  <div class="price">${priceLine(p)}</div>
  <div class="delivery">${method.includes('面交') ? place : '快递发货'} · ${method}</div>
  <div class="sellerline">${p[5]} · ${age(hours)}<a href="${url}">查看商品 ↗</a></div></div></article>`;
}
function detail() {
  const id=Number(new URLSearchParams(location.search).get('id'));
  const i=Number.isInteger(id) && P[id] ? id : 0;
  const p=P[i], [place,method,hours,views,,description]=specs[i];
  $('#detailContent').innerHTML=`<div class="detail-grid"><figure class="detail-figure"><div class="detail-photo">${picture(p,i)}<span class="tag">${p[2]}</span>${saveButton(i)}</div><figcaption>商品示意图</figcaption></figure>
  <section class="detail-panel"><div class="eyebrow">${p[1]} / CAMPUS FINDS</div><h1>${p[0]}</h1><div class="meta">${age(hours)}发布 · ${views} 次浏览</div>
  <div class="detail-price">${priceLine(p)}</div><div class="facts"><div><small>商品状态</small>在售</div><div><small>交易方式</small>${method}</div><div><small>${method.includes('面交')?'面交地点':'发货方式'}</small>${method.includes('面交')?place:'快递邮寄'}</div></div>
  <details class="product-notes" open><summary>商品说明与使用痕迹</summary><p class="description">${description}</p></details><div class="seller"><span class="avatar">${p[5][0]}</span><b>${p[5]}</b><a href="messages.html">联系卖家 →</a></div>
  <a class="btn block" href="order.html?product=${i}">立即购买　¥${p[3]}</a><p class="hint">请在平台内沟通，面交时先验货。</p><a href="report.html">举报商品 →</a></section></div>`;
}


document.addEventListener('DOMContentLoaded',()=>{if($('#detailContent'))detail();$('#publishForm')?.addEventListener('submit',e=>{e.preventDefault();toast('商品提交成功（原型）');setTimeout(()=>location.href='detail.html',700)});$('#authForm')?.addEventListener('submit',e=>{e.preventDefault();toast('登录成功（原型）');setTimeout(()=>location.href='mine.html',700)});$$('[data-auth-tab]').forEach(b=>b.onclick=()=>{$$('[data-auth-tab]').forEach(x=>x.classList.toggle('active',x===b));let r=b.dataset.authTab==='register';$('#authTitle').textContent=r?'创建校园账号':'欢迎回来';$('#phoneField').hidden=!r;$('#authSubmit').textContent=r?'注册并登录':'登录'});$$('[data-mine-tab]').forEach(b=>b.onclick=()=>{$$('[data-mine-tab]').forEach(x=>x.classList.toggle('active',x===b));let k=b.dataset.mineTab;$('#minePanel').innerHTML=k==='购买'?'<a class="btn" href="order.html">交易订单</a>　<a class="btn light" href="history.html">历史订单</a>':k==='收藏'?P.map((p,i)=>({p,i})).filter(x=>JSON.parse(localStorage.favs||'[]').includes(x.i)).map(x=>card(x.p,x.i)).join('')||'<div class="empty">暂无收藏</div>':`<div class="empty">${k}记录将在登录后同步展示。<br><br><a class="btn" href="publish.html">发布闲置</a></div>`});$$('[data-toast]').forEach(b=>b.onclick=()=>toast(b.dataset.toast))});
