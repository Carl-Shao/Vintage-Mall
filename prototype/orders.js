const historyPage = document.querySelector('.orders').dataset.page === 'history';
const storeKey = 'vintage-campus-orders-v1';
const seeds = [
  {id:'VC261210001',item:0,date:'2026-12-10',role:'buy',state:'待支付',way:'面交'},
  {id:'VC261208012',item:5,date:'2026-12-08',role:'buy',state:'待交易',way:'邮寄'},
  {id:'VC261207005',item:6,date:'2026-12-07',role:'sell',state:'待交易',way:'面交'},
  {id:'VC261201007',item:1,date:'2026-12-01',role:'buy',state:'已完成',way:'面交'},
  {id:'VC261128003',item:3,date:'2026-11-28',role:'buy',state:'已取消',way:'邮寄'},
  {id:'VC261203002',item:2,date:'2026-12-03',role:'sell',state:'已完成',way:'面交'}
];
function readOrders() {
  try { return JSON.parse(localStorage.getItem(storeKey)) || seeds; } catch { return seeds; }
}
function persist() { localStorage.setItem(storeKey,JSON.stringify(orders)); }
let orders=readOrders(), role='buy';
function closed(o) { return ['已完成','已取消','已退款'].includes(o.state); }
const query = new URLSearchParams(location.search);
if (!historyPage && /^\d+$/.test(query.get('product') || '')) {
  const item=Number(query.get('product'));
  if (P[item]) {
    let existing=orders.find(o=>o.item===item && o.role==='buy' && !closed(o));
    if (!existing) {
      const today=new Date();
      const date=[today.getFullYear(),String(today.getMonth()+1).padStart(2,'0'),String(today.getDate()).padStart(2,'0')].join('-');
      existing={id:'VC'+Date.now(),item,date,role,state:'待支付',way:specs[item][1].split(' / ')[0]};
      orders.unshift(existing);
      persist();
    }
    window.history.replaceState(null,'','order.html#'+existing.id);
  }
}
function controls(o) {
  if (closed(o)) return '';
  if (o.state==='待支付') return `<div class="settle"><label>交易方式 <select data-way>${specs[o.item][1].split(' / ').map(w=>`<option ${w===o.way?'selected':''}>${w}</option>`).join('')}</select></label>
  <label class="handoff">${o.way==='面交'?'面交地点 / 时间':'收件人、地址及电话'}<input data-handoff placeholder="${o.way==='面交'?specs[o.item][0]:'填写收件信息'}"></label>
  <button class="btn" data-act="支付">模拟支付 ¥${P[o.item][3]}</button><button class="text-action" data-act="取消">取消订单</button></div>`;
  return `<div class="settle"><span>${o.way==='面交'?'面交地点 · '+specs[o.item][0]:o.shipped?'卖家已发货':'等待卖家发货'}</span>
  ${o.role==='buy'?'<button class="btn" data-act="收货">确认收货</button><button class="text-action" data-act="退款">申请退款</button>':o.way==='邮寄'&&!o.shipped?'<button class="btn" data-act="发货">确认发货</button>':'<a class="text-action" href="messages.html">联系买家 →</a>'}</div>`;
}
function renderOrders() {
  const list=orders.filter(o=>closed(o)===historyPage && o.role===role).sort((a,b)=>b.date.localeCompare(a.date));
  const focusId=location.hash.slice(1);
  if(focusId) list.sort((a,b)=>Number(b.id===focusId)-Number(a.id===focusId));
  $('#records').innerHTML=list.map(o=>{
    const p=P[o.item];
    return `<article class="record" id="${o.id}"><header><span>${o.date}　·　订单号 ${o.id}</span><strong class="state" data-state="${o.state}">${o.state}</strong></header>
    <div class="record-body"><a class="record-photo" href="detail.html?id=${o.item}">${picture(p,o.item)}</a><div><h3><a href="detail.html?id=${o.item}">${p[0]}</a></h3>
    <span class="condition">${p[2]}</span>　${o.way}<p>${o.role==='buy'?'卖家 · '+p[5]:'买家 · 小徐'}</p></div>
    <div class="record-total"><small>订单金额</small><strong>¥${p[3]}</strong></div></div>${controls(o)}</article>`;
  }).join('') || '<p class="empty">这里暂时没有订单。</p>';
  for (const o of list) {
    const input=document.getElementById(o.id)?.querySelector('[data-handoff]');
    if(input) input.value=o.handoff || (o.way==='面交'?specs[o.item][0]:'');
  }
}
$$('[data-role]').forEach(b=>b.onclick=()=>{
  role=b.dataset.role;
  $$('[data-role]').forEach(t=>t.setAttribute('aria-pressed',String(t===b)));
  renderOrders();
});
const records=$('#records');
records.onchange=e=>{
  const o=orders.find(o=>o.id===e.target.closest('.record')?.id);
  if(!o)return;
  if(e.target.matches('[data-way]')) {o.way=e.target.value;o.handoff='';persist();renderOrders();}
  if(e.target.matches('[data-handoff]')) {o.handoff=e.target.value.trim();persist();}
};
records.onclick=e=>{
  const action=e.target.closest('[data-act]')?.dataset.act;
  if(!action)return;
  const o=orders.find(o=>o.id===e.target.closest('.record').id);
  if(action==='支付' && o.way==='邮寄' && !o.handoff) {toast('请先填写收件信息');return;}
  if(action==='发货')o.shipped=true;
  else o.state=({支付:'待交易',取消:'已取消',收货:'已完成',退款:'已退款'})[action];
  persist();
  if(closed(o)) location.href='history.html#'+o.id;
  else {renderOrders();toast(action==='支付'?'演示支付成功':'已记录发货');}
};
const selectedOrder=orders.find(o=>o.id===location.hash.slice(1));
document.querySelector('[data-role="'+(selectedOrder?.role || 'buy')+'"]').click();
