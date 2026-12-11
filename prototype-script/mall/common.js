/* 原型数据与公共组件。图片默认走 loremflickr（按关键词取图），失败时显示灰色相机占位。
   用自己的照片：把 ITEMS 每项的 imgs 改成 ['img/ipad1.jpg',...] */
const IC={
search:'<circle cx="11" cy="11" r="7"/><path d="m20 20-3.5-3.5"/>',heart:'<path d="M12 20s-7-4.5-9-9a5 5 0 0 1 9-3 5 5 0 0 1 9 3c-2 4.5-9 9-9 9z"/>',
chat:'<path d="M21 12a8 8 0 0 1-11.5 7.2L4 20l1-4.5A8 8 0 1 1 21 12z"/>',user:'<circle cx="12" cy="8" r="4"/><path d="M4 21a8 8 0 0 1 16 0"/>',
plus:'<path d="M12 5v14M5 12h14"/>',home:'<path d="m3 11 9-8 9 8v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/>',bag:'<path d="M5 8h14l-1 12H6z"/><path d="M9 8a3 3 0 0 1 6 0"/>',
flag:'<path d="M5 21V4h12l-2 4 2 4H5"/>',shield:'<path d="M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z"/><path d="m9 12 2 2 4-4"/>',pin:'<path d="M12 21s7-6 7-11a7 7 0 0 0-14 0c0 5 7 11 7 11z"/><circle cx="12" cy="10" r="2.5"/>',
check:'<path d="m5 12 5 5 9-10"/>',camera:'<path d="M4 8h3l2-3h6l2 3h3v11H4z"/><circle cx="12" cy="13" r="3.5"/>',
tag:'<path d="M3 12V4h8l10 10-8 8z"/><circle cx="7.5" cy="8.5" r="1.2"/>',phone:'<rect x="7" y="2" width="10" height="20" rx="2"/><path d="M11 18h2"/>',
book:'<path d="M4 4h6a2 2 0 0 1 2 2v14a2 2 0 0 0-2-2H4z"/><path d="M20 4h-6a2 2 0 0 0-2 2v14a2 2 0 0 1 2-2h6z"/>',bulb:'<path d="M9 21h6M12 3a6 6 0 0 0-4 10c1 1 1 2 1 3h6c0-1 0-2 1-3a6 6 0 0 0-4-10z"/>',
shirt:'<path d="m8 3-5 3 2 4 3-1v12h8V9l3 1 2-4-5-3a4 4 0 0 1-8 0z"/>',ball:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18"/>',
spark:'<path d="M12 3l2 5 5 2-5 2-2 5-2-5-5-2 5-2z"/>',music:'<path d="M9 18V5l11-2v13"/><circle cx="6" cy="18" r="3"/><circle cx="17" cy="16" r="3"/>',
grid:'<rect x="4" y="4" width="7" height="7" rx="1"/><rect x="13" y="4" width="7" height="7" rx="1"/><rect x="4" y="13" width="7" height="7" rx="1"/><rect x="13" y="13" width="7" height="7" rx="1"/>',
mark:'<path d="M6 3h12v18l-6-4-6 4z"/>',clock:'<circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/>',star:'<path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z"/>',truck:'<path d="M2 6h11v10H2zM13 9h5l3 3v4h-8"/><circle cx="7" cy="18" r="2"/><circle cx="17" cy="18" r="2"/>',
dots:'<circle cx="5" cy="12" r="1.5"/><circle cx="12" cy="12" r="1.5"/><circle cx="19" cy="12" r="1.5"/>',share:'<path d="M4 12v7h16v-7M12 3v12M8 7l4-4 4 4"/>',left:'<path d="m15 5-7 7 7 7"/>',right:'<path d="m9 5 7 7-7 7"/>'};
const ic=(n,c='')=>`<svg class="i ${c}" viewBox="0 0 24 24">${IC[n]}</svg>`;
const CATS=[['全部','tag'],['数码','phone'],['书籍','book'],['生活','bulb'],['服饰','shirt'],['运动','ball'],['美妆','spark'],['乐器','music'],['其他','grid']];
const mk=(id,t,cat,kw,cond,price,old,way,loc,views,seller,cred,deals,st,time,desc)=>({id,t,cat,kw,cond,price,old,way,loc,views,seller,cred,deals,st,time,desc,imgs:[1,2,3,4].map(n=>`https://loremflickr.com/800/800/${kw}?lock=${id*10+n}`)});
const ITEMS=[
mk(1,'iPad Air 5 64G 星光色 带 Pencil 2 代','数码','ipad,tablet','95新',2600,4399,['面交','邮寄'],'东区宿舍楼下',326,'小林',98,23,'在售','2 小时前','2023 年 3 月购买，大三课程笔记用，无磕碰无划痕，电池效率 96%。附原装充电线、原盒、备用笔尖 2 个。毕业换电脑所以出售，可当面验机。'),
mk(2,'考研英语黄皮书 + 张宇高数十八讲 全套','书籍','textbook,books','9成新',68,210,['面交'],'图书馆门口',128,'阿哲',92,8,'在售','5 小时前','上岸学长出书。有少量铅笔笔记，可擦。全套 5 本，打包出售，不拆卖。'),
mk(3,'宿舍可折叠床上书桌 + 小米护眼台灯','生活','desk,lamp','8成新',35,129,['面交','邮寄'],'西区快递站',77,'毕业的学姐',100,41,'在售','昨天','毕业清仓，都能正常使用，桌子承重没问题。两件一起拿更划算。'),
mk(4,'Nike Air Force 篮球鞋 42 码','运动','sneakers,shoes','95新',240,699,['邮寄'],'',210,'老王',85,5,'预定','昨天','穿过三次，鞋底几乎没磨损，换了尺码所以出。'),
mk(5,'优衣库轻型羽绒服 L 码 黑色','服饰','jacket,puffer','9成新',120,499,['面交'],'南门',95,'Coco',96,17,'在售','2 天前','干洗过，没有破损，身高 175 穿合适。'),
mk(6,'罗技 MX Master 3S 无线鼠标','数码','computer,mouse','全新',310,599,['面交','邮寄'],'实验楼',402,'计算机小李',99,30,'在售','3 天前','抽奖赢的，一直没拆封，带发票。'),
mk(7,'尤尼克斯羽毛球拍 + 球包','运动','badminton,racket','8成新',85,300,['面交'],'体育馆',61,'阿哲',92,8,'在售','3 天前','拍线上月刚换，手感不错，适合入门到进阶。'),
mk(8,'《算法导论》第三版 笔记齐全','书籍','book,library','9成新',45,128,['面交','邮寄'],'图书馆门口',150,'小林',98,23,'已售','5 天前','书页干净，笔记在重点章节。'),
mk(9,'佳能 EOS M50 微单 + 18-150 镜头','数码','camera,mirrorless','9成新',2980,5600,['面交'],'艺术学院',512,'摄影社阿杰',97,12,'在售','6 小时前','快门数约 6000，拍毕业照很合适。附两块电池、64G 卡。'),
mk(10,'IKEA 帆布单人懒人沙发','生活','beanbag,sofa','8成新',90,299,['面交'],'北区宿舍',44,'Coco',96,17,'在售','4 天前','搬宿舍带不走，罩子可拆洗。'),
mk(11,'雅马哈 F310 民谣吉他 附琴包','乐器','acoustic,guitar','9成新',420,899,['面交'],'音乐学院',189,'吉他社阿凯',94,9,'在售','1 周前','刚换过琴弦，附变调夹、拨片、琴包。'),
mk(12,'Kindle Paperwhite 5 8G','数码','ebook,reader','95新',520,1068,['面交','邮寄'],'东区宿舍楼下',233,'小林',98,23,'在售','1 周前','带保护套，屏幕无划痕，已解除绑定。')];
const $=s=>document.querySelector(s),$$=s=>[...document.querySelectorAll(s)];
const AVC=['#F5EAFE','#ffe1d6','#d9f0e1','#ece0f7','#fdebb6'];
const avatar=(n,s=36)=>`<i class="av" style="--s:${s}px;--c:${AVC[n.charCodeAt(0)%5]}">${n[0]}</i>`;
const off=i=>Math.round((1-i.price/i.old)*100);
function header(active){
document.body.insertAdjacentHTML('afterbegin',`<div class="toolbar">实名认证用户 · 平台担保交易 — 面交请选人多的公共场所</div><header class="top"><div class="l"><a class="logo" href="index.html" title="校园闲置">闲</a><span class="brand"><b>校园闲置</b><em>CAMPUS MARKET</em></span>
<form class="search" onsubmit="event.preventDefault();location.href='index.html?q='+encodeURIComponent(this.q.value)">${ic('search')}<input name="q" placeholder="搜索闲置物品" aria-label="搜索"></form></div>
<nav class="mid"><a href="index.html" class="${active=='index'?'on':''}" title="首页">${ic('home')}首页</a><a href="mine.html#fav" title="收藏">${ic('heart')}收藏</a><a href="order.html" class="${active=='order'?'on':''}" title="订单">${ic('bag')}订单</a></nav>
<div class="r"><a class="rb hide" href="publish.html" title="发布">${ic('plus')}</a><a class="rb" href="#" onclick="toast('站内消息：下一阶段设计');return false" title="消息">${ic('chat')}<span class="n">2</span></a><a class="rb" href="mine.html" title="我的">${ic('user')}</a></div></header><div class="toast" id="toast"></div>
<nav class="tabbar"><a href="index.html" class="${active=='index'?'on':''}">${ic('home')}首页</a><a href="order.html" class="${active=='order'?'on':''}">${ic('bag')}订单</a><a href="publish.html" class="${active=='publish'?'on':''}">${ic('plus')}发布</a><a href="mine.html" class="${active=='mine'?'on':''}">${ic('user')}我的</a></nav>`)}
function toast(m){const t=$('#toast');t.textContent=m;t.classList.add('show');clearTimeout(t._t);t._t=setTimeout(()=>t.classList.remove('show'),1900)}
function card(i,fav){const gone=i.st!='在售';return `<a class="pc ${gone?'gone':''}" href="detail.html?id=${i.id}"><div class="pm">${ic('camera')}<img src="${i.imgs[0]}" alt="" loading="lazy" onerror="this.remove()">${gone?`<span class="badge">${i.st}</span>`:''}
<button class="heart ${fav?'on':''}" aria-label="收藏" onclick="event.preventDefault();this.classList.toggle('on');toast(this.classList.contains('on')?'已收藏':'已取消收藏')">${ic('heart')}</button></div>
<div class="pb"><h3>${i.t}</h3><div class="pp"><b>¥${i.price}</b><s>¥${i.old}</s><em>-${off(i)}%</em></div><div class="pl"><span>${i.cond}</span>·<span>${i.loc||'邮寄'}</span></div><div class="pl">${i.time}</div></div></a>`}
