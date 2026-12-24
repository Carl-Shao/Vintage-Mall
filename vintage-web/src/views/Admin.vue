<script setup>
import Rail from '../Rail.vue'
import {ref,reactive,computed,onMounted} from 'vue'
import {admin,goods,region} from '../api'
const tabs={users:'用户',orders:'订单',reports:'举报',categories:'分类',regions:'地区',channels:'支付渠道'}
const tab=ref('users'),rows=ref([]),page=ref(1),error=ref(''),keyword=ref(''),parents=ref([]),channel=ref(null)
const cat=reactive({id:null,name:'',pid:0,sortOrder:0}),area=reactive({id:null,name:''})
const parent=computed(()=>parents.value.at(-1))
const refunds=ref(null)
const showRefunds=async id=>{try{const d=await admin.refunds(id);refunds.value={id,list:d?.list??d}}catch(e){error.value=e.message}}
const S={101:'待付款',201:'待交付',301:'待收货',401:'已完成',501:'已取消'}
async function load(){
  error.value=''
  const q={page:page.value,pageSize:20}
  try{
    const t=tab.value
    const d=t==='users'?await admin.users({...q,...(keyword.value&&{keyword:keyword.value})})
      :t==='orders'?await admin.orders(q):t==='reports'?await admin.reports(q)
      :t==='categories'?await goods.categories()
      :t==='regions'?await(parent.value?admin.subRegions(parent.value):region.states())
      :channel.value?await admin.payments(channel.value):await admin.channels()
    rows.value=d.list??d
  }catch(e){rows.value=[];error.value=e.message}
}
function open(t){tab.value=t;page.value=1;parents.value=[];channel.value=null;rows.value=[];load()}
async function act(fn,ask){if(ask&&!confirm(ask))return;try{await fn();await load()}catch(e){error.value=e.message}}
const saveCat=()=>act(async()=>{const b={name:cat.name,pid:cat.pid,sortOrder:cat.sortOrder};await(cat.id?admin.editCategory(cat.id,b):admin.addCategory(b));Object.assign(cat,{id:null,name:''})})
const saveArea=()=>act(async()=>{await(area.id?admin.editRegion(area.id,{name:area.name}):admin.addRegion(parent.value,{name:area.name}));Object.assign(area,{id:null,name:''})})
onMounted(load)
</script>
<template><Rail title="管理后台">
<div class="order-tabs"><button v-for="(n,k) in tabs" :key="k" :aria-pressed="tab===k" @click="open(k)">{{n}}</button></div>
<p role="alert">{{error}}</p>
<form class="form-card" v-if="tab==='users'" @submit.prevent="page=1;load()"><div class="field"><input v-model.trim="keyword" placeholder="搜索用户"></div><button class="btn">搜索</button></form>
<form class="form-card" v-if="tab==='categories'" @submit.prevent="saveCat"><div class="field"><input v-model.trim="cat.name" required placeholder="分类名称"></div><label>上级编号<input v-model.number="cat.pid" type="number" min="0"></label><label>排序<input v-model.number="cat.sortOrder" type="number"></label><button class="btn">{{cat.id?'保存分类':'添加分类'}}</button></form>
<form class="form-card" v-if="tab==='regions'&&parent" @submit.prevent="saveArea"><button class="btn" type="button" @click="parents.pop();load()">返回上级</button><div class="field"><input v-model.trim="area.name" required placeholder="地区名称"></div><button class="btn">{{area.id?'保存地区':'添加下级地区'}}</button></form>
<button class="btn" v-if="channel" @click="open('channels')">返回渠道列表</button>
<p v-if="!rows.length&&!error">暂无数据。</p>
<div v-for="r in rows" :key="r.id">
  <p v-if="tab==='users'">#{{r.id}} {{r.nickname??r.username??r.name}}
    <button class="btn" @click="act(()=>admin.ban(r.id),'确定封禁该用户？')">封禁</button><button class="btn" @click="act(()=>admin.unban(r.id))">解封</button></p>
  <p v-else-if="tab==='orders'">{{r.orderSn}} {{r.productName}} {{S[r.status]}}
    <button class="btn" v-if="r.status===101||r.status===201" @click="act(()=>admin.cancelOrder(r.orderSn),'确定强制取消？')">强制取消</button></p>
  <p v-else-if="tab==='reports'">商品 {{r.productId}}：{{r.reason}}
    <button class="btn" @click="act(()=>admin.handleReport(r.id,true),'确认举报成立？')">举报成立</button><button class="btn" @click="act(()=>admin.handleReport(r.id,false))">驳回</button>
    <button class="btn" @click="act(()=>admin.banProduct(r.productId),'确定封禁该商品？')">封禁商品</button></p>
  <p v-else-if="tab==='categories'">#{{r.id}} {{r.name}}
    <button class="btn" @click="Object.assign(cat,{id:r.id,name:r.name,pid:r.pid??0,sortOrder:r.sortOrder??0})">编辑</button><button class="btn" @click="act(()=>admin.delCategory(r.id),'确定删除分类？')">删除</button></p>
  <p v-else-if="tab==='regions'">{{r.name}}
    <button class="btn" @click="parents.push(r.id);load()">查看下级</button><button class="btn" v-if="parent" @click="Object.assign(area,{id:r.id,name:r.name})">编辑</button>
    <button class="btn" @click="act(()=>admin.suspend(r.id),'确定停用？')">停用</button><button class="btn" @click="act(()=>admin.resume(r.id))">启用</button><button class="btn" @click="act(()=>admin.delRegion(r.id),'确定删除地区？')">删除</button></p>
  <p v-else-if="!channel">{{r.name??r.id}}
    <button class="btn" @click="channel=r.id;load()">支付记录</button><button class="btn" @click="act(()=>admin.channelValid(r.id,true))">启用</button><button class="btn" @click="act(()=>admin.channelValid(r.id,false),'确定停用渠道？')">停用</button></p>
  <details v-else><summary>支付 #{{r.id}}</summary><pre>{{r}}</pre><button class="btn" @click="showRefunds(r.id)">查询退款</button><pre v-if="refunds?.id===r.id">{{refunds.list?.length?refunds.list:'没有退款记录'}}</pre></details>
</div>
<template v-if="['users','orders','reports'].includes(tab)"><button class="btn" :disabled="page<2" @click="page--;load()">上一页</button><button class="btn" :disabled="rows.length<20" @click="page++;load()">下一页</button></template>
</Rail></template>
