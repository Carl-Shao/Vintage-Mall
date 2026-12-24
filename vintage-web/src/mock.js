const now=()=>new Date().toISOString()
const seed=()=>({id:100,
users:[['demo','小明',0],['seller','林同学',0],['admin','管理员',1]].map(([username,nickname,level],i)=>({id:i+1,username,nickname,level,password:'123456',mobile:'13800000000',avatar:'',campusId:1})),
cats:['数码','教科书','服饰','家具','宿舍用品','体育&户外'].map((name,i)=>({id:i+1,name,pid:0,sortOrder:i})),
products:['降噪耳机','高数教材','牛仔外套','实木书桌','护眼台灯','羽毛球拍','机械键盘','考研资料','帆布书包','折叠椅'].map((title,i)=>({id:i+1,sellerId:2,categoryId:[1,2,3,4,5,6,1,2,3,4][i],title,price:(i+2)*1500,coverImage:`/images/product-${i+1}.webp`,status:2,conditionLevel:4,deliveryType:3,freightFee:800,place:'图书馆门口',description:title+'，自用闲置，功能正常。',views:20+i})),
addresses:[{id:1,userId:1,regionId:11,consignee:'小明',mobile:'13800000000',addressDetail:'3号宿舍楼 502'}],
orders:[],favorites:[],footprints:[],messages:[],reviews:[],reports:[],
regions:[{id:1,pid:0,name:'广东省'},{id:11,pid:1,name:'广州市'}],channels:[{id:1,name:'支付宝（模拟）',status:0}],refunds:[]})
let db=JSON.parse(localStorage.getItem('mockdb2')||'null')||seed()
const fail=(m,s=400)=>{throw Object.assign(new Error(m),{status:s})}
const page=(list,q)=>{const p=+q.page||1,n=+q.pageSize||10;return{list:list.slice((p-1)*n,p*n),page:p,pageSize:n}}
const find=(t,i)=>db[t].find(x=>x.id===+i)||fail('记录不存在',404)
const add=(t,v)=>{const x={id:++db.id,...v,gmtCreate:now()};db[t].push(x);return x}
const del=(t,i)=>{db[t]=db[t].filter(x=>x.id!==+i)}
let me
const need=()=>me||fail('请先登录',401)
const product=b=>({...b,coverImage:b.images[0]})
const move=(sn,from,to,who,extra)=>{const o=db.orders.find(x=>x.orderSn===sn)||fail('订单不存在',404)
  if(who&&o[who]!==need().id)fail('无权操作',403);if(!from.includes(o.status))fail('当前状态不能执行该操作')
  Object.assign(o,extra,{status:to});if(to===501)find('products',o.productId).status=2;if(to===201){o.paymentId=++db.id}return o}
const routes={
'POST /user/users/register':(_,b)=>{if(db.users.some(u=>u.username===b.username))fail('用户名已存在');add('users',{...b,level:0})},
'POST /user/users/login':(_,b)=>String((db.users.find(u=>u.username===b.username&&u.password===b.password)||fail('用户名或密码错误',401)).id),
'GET /user/users/self':()=>need(),
'PUT /user/users/self':(_,b)=>{Object.assign(need(),b)},
'PUT /user/users/self/password':(_,b)=>{if(need().password!==b.oldPassword)fail('原密码错误');me.password=b.newPassword},
'GET /user/users/self/addresses':()=>db.addresses.filter(a=>a.userId===need().id),
'POST /user/users/self/addresses':(_,b)=>add('addresses',{...b,userId:need().id}),
'PUT /user/users/self/addresses/:':(_,b,i)=>{Object.assign(find('addresses',i),b)},
'PUT /user/users/self/addresses/:/default':()=>{},
'DELETE /user/users/self/addresses/:':(_,b,i)=>del('addresses',i),
'GET /user/users/self/messages':()=>db.messages.filter(m=>m.senderId===need().id||m.receiverId===me.id),
'POST /user/users/self/messages':(_,b)=>add('messages',{...b,senderId:need().id}),
'GET /goods/categories':()=>db.cats,
'GET /goods/products':q=>page(db.products.filter(p=>p.status===2&&(!q.categoryId||p.categoryId===+q.categoryId)&&(!q.keyword||p.title.includes(q.keyword))),q),
'GET /goods/products/:':(_,b,i)=>{const p=find('products',i),s=find('users',p.sellerId);p.views++
  if(me){db.footprints=db.footprints.filter(f=>!(f.userId===me.id&&f.productId===p.id));add('footprints',{userId:me.id,productId:p.id})}
  return{product:p,seller:{id:s.id,nickname:s.nickname},place:p.place,views:p.views,detail:{images:p.images||[p.coverImage],description:p.description}}},
'POST /goods/products':(_,b)=>add('products',{...product(b),sellerId:need().id,status:2,views:0}),
'PUT /goods/products/:':(_,b,i)=>{Object.assign(find('products',i),product(b))},
'DELETE /goods/products/:':(_,b,i)=>del('products',i),
'PUT /goods/products/:/onshelf':(_,b,i)=>{find('products',i).status=2},
'PUT /goods/products/:/offshelf':(_,b,i)=>{find('products',i).status=3},
'GET /goods/users/self/products':q=>page(db.products.filter(p=>p.sellerId===need().id),q),
'POST /goods/products/:/favorite':(_,b,i)=>{need();if(!db.favorites.some(f=>f.userId===me.id&&f.productId===+i))add('favorites',{userId:me.id,productId:+i})},
'DELETE /goods/products/:/favorite':(_,b,i)=>{db.favorites=db.favorites.filter(f=>!(f.userId===need().id&&f.productId===+i))},
'GET /goods/users/self/favorites':q=>page(db.favorites.filter(f=>f.userId===need().id).map(f=>find('products',f.productId)),q),
'GET /goods/users/self/footprints':q=>page(db.footprints.filter(f=>f.userId===need().id),q),
'DELETE /goods/users/self/footprints/:':(_,b,i)=>{db.footprints=db.footprints.filter(f=>f.id!==+i&&f.productId!==+i)},
'POST /goods/products/:/reports':(_,b,i)=>add('reports',{...b,productId:+i,reporterId:need().id,status:0}),
'POST /prodorder/orders':(_,b)=>{const p=find('products',b.productId);if(p.status!==2)fail('商品不可购买');if(p.sellerId===need().id)fail('不能购买自己的商品');p.status=4
  const a=b.deliveryType===2?find('addresses',b.addressId):null
  return add('orders',{orderSn:'VM-'+Date.now().toString(16),buyerId:me.id,sellerId:p.sellerId,productId:p.id,productName:p.title,productImage:p.coverImage,deliveryType:b.deliveryType,totalPrice:p.price+(a?p.freightFee:0),status:101,address:a?a.addressDetail:b.place,consignee:a?.consignee,mobile:a?.mobile})},
'GET /prodorder/orders/bought':q=>page(db.orders.filter(o=>o.buyerId===need().id&&(!q.status||o.status===+q.status)),q),
'GET /prodorder/orders/sold':q=>page(db.orders.filter(o=>o.sellerId===need().id&&(!q.status||o.status===+q.status)),q),
'GET /prodorder/orders/:':(_,b,sn)=>db.orders.find(o=>o.orderSn===sn)||fail('订单不存在',404),
'POST /prodorder/orders/:/payment':(_,b,sn)=>({id:move(sn,[101],201,'buyerId').paymentId}),
'PUT /prodorder/orders/:/deliver':(_,b,sn)=>{move(sn,[201],301,'sellerId',b)},
'PUT /prodorder/orders/:/receipt':(_,b,sn)=>{move(sn,[301],401,'buyerId')},
'PUT /prodorder/orders/:/cancel':(_,b,sn)=>{move(sn,[101,201],501)},
'POST /prodorder/orders/:/review':(_,b,i)=>{const o=find('orders',i);add('reviews',{...b,orderId:o.id,reviewerId:need().id,recipientId:me.id===o.buyerId?o.sellerId:o.buyerId})},
'GET /prodorder/users/:/reviews':(_,b,i)=>db.reviews.filter(r=>r.recipientId===+i),
'GET /region/regions/states':()=>db.regions.filter(r=>!r.pid),
'GET /region/regions/:/subregions':(_,b,i)=>db.regions.filter(r=>r.pid===+i),
'GET /user/admin/users':q=>page(db.users.filter(u=>!q.keyword||u.nickname.includes(q.keyword)),q),
'PUT /user/admin/users/:/ban':()=>{},'PUT /user/admin/users/:/unban':()=>{},
'GET /prodorder/admin/orders':q=>page(db.orders,q),
'PUT /prodorder/admin/orders/:/cancel':(_,b,sn)=>{move(sn,[101,201],501)},
'POST /goods/admin/categories':(_,b)=>add('cats',b),
'PUT /goods/admin/categories/:':(_,b,i)=>{Object.assign(find('cats',i),b)},
'DELETE /goods/admin/categories/:':(_,b,i)=>del('cats',i),
'PUT /goods/admin/products/:/ban':(_,b,i)=>{find('products',i).status=5},
'GET /goods/admin/reports':q=>page(db.reports.filter(r=>!r.status),q),
'PUT /goods/admin/reports/:':(q,b,i)=>{find('reports',i).status=q.upheld==='true'?1:2},
'GET /region/admin/regions/:/subregions':(_,b,i)=>db.regions.filter(r=>r.pid===+i),
'POST /region/admin/regions/:/subregions':(_,b,i)=>add('regions',{...b,pid:+i}),
'PUT /region/admin/regions/:':(_,b,i)=>{Object.assign(find('regions',i),b)},
'DELETE /region/admin/regions/:':(_,b,i)=>del('regions',i),
'PUT /region/admin/regions/:/suspend':()=>{},'PUT /region/admin/regions/:/resume':()=>{},
'GET /payment/channels':()=>db.channels,
'PUT /payment/channels/:/valid':()=>{},'PUT /payment/channels/:/invalid':()=>{},
'GET /payment/channels/:/payments':()=>db.orders.filter(o=>o.paymentId).map(o=>({id:o.paymentId,amount:o.totalPrice,orderSn:o.orderSn})),
'GET /payment/payments/:/refunds':()=>db.refunds}
export function handle(method,url,body,token){
  const u=new URL(url,'http://mock'),parts=u.pathname.split('/')
  me=db.users.find(x=>String(x.id)===token)
  for(const [key,fn] of Object.entries(routes).sort((a,b)=>a[0].split(':').length-b[0].split(':').length)){
    const [m,path]=key.split(' '),seg=path.split('/')
    if(m!==method||seg.length!==parts.length||!seg.every((s,i)=>s===':'||s===parts[i]))continue
    if(path.includes('/admin/')&&need().level!==1)fail('需要管理员账号',403)
    const data=fn(Object.fromEntries(u.searchParams),body,parts[seg.indexOf(':')])
    localStorage.setItem('mockdb2',JSON.stringify(db));return data??null
  }
  fail('mock 未实现：'+method+' '+u.pathname,404)
}
export function install(){
  window.fetch=async(url,o={})=>{
    await new Promise(r=>setTimeout(r,200))
    let status=200,body
    try{body={data:handle(o.method||'GET',url,o.body&&JSON.parse(o.body),o.headers?.authorization)}}catch(e){status=e.status||500;body={errmsg:e.message}}
    return new Response(JSON.stringify(body),{status,headers:{'Content-Type':'application/json'}})
  }
}
