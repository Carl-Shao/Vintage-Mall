import {ref} from 'vue'
export const pending=ref(0)
async function r(method,url,body){
  pending.value++
  try{return await send(method,url,body)}finally{pending.value--}
}
async function send(method,url,body){
  const t=localStorage.getItem('token')
  const form=typeof FormData!=='undefined'&&body instanceof FormData
  const res=await fetch(url,{method,headers:{...(!form&&body&&{'Content-Type':'application/json'}),...(t&&{authorization:t})},body:form?body:body&&JSON.stringify(body)})
  const j=await res.json().catch(()=>({}))
  if(res.status===401&&!url.endsWith('/login')){localStorage.removeItem('token');location.assign('/login?next='+encodeURIComponent(location.pathname+location.search))}
  if(!res.ok)throw new Error(j.errmsg||j.message||'请求失败')
  return j.data
}
const G=u=>q=>r('GET',u+(q?'?'+new URLSearchParams(q):''))
const P=(u,b)=>r('POST',u,b), U=(u,b)=>r('PUT',u,b), D=u=>r('DELETE',u)
const u='/user',g='/goods',o='/prodorder',p='/payment',a='/region'
export const user={register:b=>P(u+'/users/register',b),login:b=>P(u+'/users/login',b).then(r=>r.token??r),profile:i=>G(`${u}/users/${i}`)(),self:G(u+'/users/self'),update:b=>U(u+'/users/self',b),password:b=>U(u+'/users/self/password',b),
 addresses:G(u+'/users/self/addresses'),addAddress:b=>P(u+'/users/self/addresses',b),editAddress:(i,b)=>U(`${u}/users/self/addresses/${i}`,b),defaultAddress:i=>U(`${u}/users/self/addresses/${i}/default`),delAddress:i=>D(`${u}/users/self/addresses/${i}`),
 messages:G(u+'/users/self/messages'),send:b=>P(u+'/users/self/messages',b)}
export const goods={categories:G(g+'/categories'),list:G(g+'/products'),detail:i=>G(`${g}/products/${i}`)(),publish:b=>P(g+'/products',b),edit:(i,b)=>U(`${g}/products/${i}`,b),remove:i=>D(`${g}/products/${i}`),onshelf:i=>U(`${g}/products/${i}/onshelf`),offshelf:i=>U(`${g}/products/${i}/offshelf`),upload:file=>{const fd=new FormData();fd.append('file',file);return r('POST',g+'/uploads',fd).then(d=>d?.url??d)},
 mine:G(g+'/users/self/products'),favorite:i=>P(`${g}/products/${i}/favorite`),unfavorite:i=>D(`${g}/products/${i}/favorite`),favorites:G(g+'/users/self/favorites'),footprints:G(g+'/users/self/footprints'),delFootprint:i=>D(`${g}/users/self/footprints/${i}`),report:(i,b)=>P(`${g}/products/${i}/reports`,b)}
export const order={create:b=>P(o+'/orders',b),bought:G(o+'/orders/bought'),sold:G(o+'/orders/sold'),detail:s=>G(`${o}/orders/${s}`)(),pay:s=>P(`${o}/orders/${s}/payment`),deliver:(s,b)=>U(`${o}/orders/${s}/deliver`,b),receipt:s=>U(`${o}/orders/${s}/receipt`),cancel:s=>U(`${o}/orders/${s}/cancel`),review:(i,b)=>P(`${o}/orders/${i}/review`,b),reviews:i=>G(`${o}/users/${i}/reviews`)()}
export const region={states:G(a+'/regions/states'),sub:i=>G(`${a}/regions/${i}/subregions`)(),detail:i=>G(`${a}/regions/${i}`)()}
export const admin={users:G(u+'/admin/users'),ban:i=>U(`${u}/admin/users/${i}/ban`),unban:i=>U(`${u}/admin/users/${i}/unban`),orders:G(o+'/admin/orders'),cancelOrder:s=>U(`${o}/admin/orders/${s}/cancel`),
 addCategory:b=>P(g+'/admin/categories',b),editCategory:(i,b)=>U(`${g}/admin/categories/${i}`,b),delCategory:i=>D(`${g}/admin/categories/${i}`),banProduct:i=>U(`${g}/admin/products/${i}/ban`),reports:G(g+'/admin/reports'),handleReport:(i,upheld)=>U(`${g}/admin/reports/${i}?upheld=${upheld}`),
 subRegions:i=>G(`${a}/admin/regions/${i}/subregions`)(),addRegion:(i,b)=>P(`${a}/admin/regions/${i}/subregions`,b),editRegion:(i,b)=>U(`${a}/admin/regions/${i}`,b),delRegion:i=>D(`${a}/admin/regions/${i}`),suspend:i=>U(`${a}/admin/regions/${i}/suspend`),resume:i=>U(`${a}/admin/regions/${i}/resume`),
 channelValid:(i,ok)=>U(`${p}/channels/${i}/${ok?'valid':'invalid'}`),refund:i=>G(`${p}/refunds/${i}`)(),refunds:i=>G(`${p}/payments/${i}/refunds`)(),payments:i=>G(`${p}/channels/${i}/payments`)(),channels:G(p+'/channels')}
