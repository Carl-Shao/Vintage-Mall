const COLORS=['#dfe6ff','#ffe9b8','#d5f3ea','#ffdfe0','#e8defa','#e1f0ff'];
const ITEMS=[
{id:1,t:'iPad Air 5 64G 蓝色 带Apple Pencil二代',cat:'数码',e:'📱',cond:'95新',price:2600,old:4399,way:['面交','邮寄'],loc:'东区宿舍楼下',views:326,seller:'小林同学',cred:98,deals:23,st:'在售',time:'2小时前'},
{id:2,t:'考研英语黄皮书+张宇高数十八讲 全套',cat:'书籍',e:'📚',cond:'9成新',price:68,old:210,way:['面交'],loc:'图书馆门口',views:128,seller:'阿哲',cred:92,deals:8,st:'在售',time:'5小时前'},
{id:3,t:'小米台灯 + 宿舍床上书桌 毕业清仓',cat:'生活',e:'💡',cond:'8成新',price:35,old:129,way:['面交','邮寄'],loc:'西区快递站',views:77,seller:'毕业的学姐',cred:100,deals:41,st:'在售',time:'昨天'},
{id:4,t:'Nike 篮球鞋 42码 穿过3次',cat:'运动',e:'👟',cond:'95新',price:240,old:699,way:['邮寄'],loc:'',views:210,seller:'老王',cred:85,deals:5,st:'预定',time:'昨天'},
{id:5,t:'优衣库羽绒服 L码 黑色',cat:'服饰',e:'🧥',cond:'9成新',price:120,old:499,way:['面交'],loc:'南门',views:95,seller:'Coco',cred:96,deals:17,st:'在售',time:'2天前'},
{id:6,t:'罗技 MX Master 3 无线鼠标',cat:'数码',e:'🖱️',cond:'全新',price:310,old:599,way:['面交','邮寄'],loc:'实验楼',views:402,seller:'计算机小李',cred:99,deals:30,st:'在售',time:'3天前'},
{id:7,t:'羽毛球拍 尤尼克斯 附球包',cat:'运动',e:'🏸',cond:'8成新',price:85,old:300,way:['面交'],loc:'体育馆',views:61,seller:'阿哲',cred:92,deals:8,st:'在售',time:'3天前'},
{id:8,t:'《算法导论》第三版 笔记齐全',cat:'书籍',e:'📖',cond:'9成新',price:45,old:128,way:['面交','邮寄'],loc:'图书馆门口',views:150,seller:'小林同学',cred:98,deals:23,st:'已售',time:'5天前'}];
const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
function header(active){document.body.insertAdjacentHTML('afterbegin',`<header class="top"><div class="wrap"><a class="logo" href="index.html"><i>换</i>校园换</a>
<form class="search" onsubmit="event.preventDefault();location.href='index.html?q='+encodeURIComponent(this.q.value)"><input name="q" placeholder="搜教材、耳机、自行车…" aria-label="搜索"><button>搜索</button></form>
<nav class="links">${[['index','首页'],['publish','发布'],['order','订单'],['mine','我的']].map(([k,n])=>`<a href="${k}.html" class="${active==k?'on':''}">${n}</a>`).join('')}<a href="login.html" class="btn sm pri">登录</a></nav></div></header><div class="toast" id="toast"></div>`)}
function toast(m){const t=$('#toast');t.textContent=m;t.classList.add('show');setTimeout(()=>t.classList.remove('show'),1800)}
function card(i){return `<a class="item" href="detail.html?id=${i.id}"><div class="ph" style="--c:${COLORS[i.id%6]}">${i.e}</div>${i.st!='在售'?`<span class="badge">${i.st}</span>`:''}
<div class="b"><h3>${i.t}</h3><div class="row" style="gap:8px;margin-top:6px"><span class="price"><small>¥</small>${i.price}</span><span class="old">¥${i.old}</span></div>
<div class="meta"><span class="tag new">${i.cond}</span><span>${i.way.join('/')}</span><span>${i.views}人看过</span></div></div></a>`}
