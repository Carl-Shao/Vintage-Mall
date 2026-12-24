<script setup>
import Rail from '../Rail.vue'
import {ref,watch,onUnmounted} from 'vue'
import {useRoute} from 'vue-router'
import {order,user} from '../api'
const S={101:'待付款',201:'待交付',301:'待收货',401:'已完成',501:'已取消'}
const D={101:'待支付',201:'待发货',301:'待收货',401:'已完成',501:'已取消'}
const route=useRoute(),role=ref('bought'),status=ref(''),page=ref(1),list=ref([]),o=ref(),me=ref(),error=ref(''),busy=ref(false),note=ref('')
async function load(){
  error.value=''
  try{
    if(route.params.sn){me.value??=(await user.self()).id;o.value=await order.detail(route.params.sn)}
    else{o.value=null;list.value=(await order[role.value]({page:page.value,pageSize:10,...(status.value&&{status:status.value})})).list}
  }catch(e){error.value=e.message}
}
watch([role,status],()=>{page.value=1})
watch([role,status,page,()=>route.params.sn],load,{immediate:true})
async function act(fn,ask){
  if(ask&&!confirm(ask))return
  busy.value=true
  try{await fn();await load()}catch(e){error.value=e.message}finally{busy.value=false}
}
const rating=ref(5),content=ref('')
const review=()=>act(async()=>{await order.review(o.value.id,{rating:rating.value,content:content.value});content.value=''})
const payTip=ref('')
let alive=true
onUnmounted(()=>alive=false)
const pay=()=>act(async()=>{
  const sn=o.value.orderSn
  await order.pay(sn)
  payTip.value='正在确认支付结果…'
  for(let i=0;i<10&&alive;i++){
    await new Promise(r=>setTimeout(r,1500))
    const latest=await order.detail(sn)
    if(latest.status!==101){payTip.value='';return}
  }
  payTip.value='暂未收到支付成功通知，请稍后刷新查看。'
})
const deliver=()=>act(()=>order.deliver(o.value.orderSn,o.value.deliveryType===2?{trackingNo:note.value}:{handoffNote:note.value}))
</script>
<template><Rail title="交易订单">
  <p role="alert">{{error}}</p>
  <template v-if="o">
    <h1>{{S[o.status]}}</h1><p>{{o.productName}}　¥{{(o.totalPrice/100).toFixed(2)}}</p>
    <p class="meta">订单号 {{o.orderSn}}</p><p>{{o.deliveryType===2?`${o.consignee} ${o.mobile} ${o.regionName||''} ${o.address}`:o.address}}</p>
    <p v-if="o.trackingNo">快递单号 {{o.trackingNo}}</p><p v-if="o.handoffNote">{{o.handoffNote}}</p>
    <template v-if="me===o.buyerId">
      <button class="btn" v-if="o.status===101" :disabled="busy" @click="pay">立即支付</button><p role="status">{{payTip}}</p>
      <button class="btn" v-if="o.status===301" :disabled="busy" @click="act(()=>order.receipt(o.orderSn),'确认已收到商品？')">确认收货</button>
    </template>
    <form class="form-card" v-if="me===o.sellerId&&o.status===201" @submit.prevent="deliver">
      <div class="field"><input v-model.trim="note" :required="o.deliveryType===2" :maxlength="o.deliveryType===2?128:255" :placeholder="o.deliveryType===2?'快递单号':'交接说明'"></div>
      <button class="btn" :disabled="busy">确认交付</button></form>
    <button class="btn" v-if="o.status===101||o.status===201" :disabled="busy" @click="act(()=>order.cancel(o.orderSn),'确定取消订单？')">取消订单</button>
    <form class="form-card" v-if="o.status===401" @submit.prevent="review"><label>评分<input v-model.number="rating" type="number" min="1" max="5" required></label><div class="field"><textarea v-model="content" maxlength="1000" placeholder="评价内容"></textarea></div><button class="btn" :disabled="busy">提交评价</button></form>
  </template>
  <template v-else>
    <div class="order-tabs"><button type="button" :aria-pressed="role==='bought'" @click="role='bought'">我买到的</button><button type="button" :aria-pressed="role==='sold'" @click="role='sold'">我卖出的</button>
      <div class="field"><select v-model="status"><option value="">全部状态</option><option v-for="(t,k) in S" :key="k" :value="k">{{t}}</option></select></div></div>
    <div id="records"><article v-for="i in list" :key="i.id" class="record"><header><span>{{new Date(i.gmtCreate).toLocaleDateString('zh-CN')}}　·　订单号 {{i.orderSn}}</span><strong class="state" :data-state="D[i.status]">{{D[i.status]}}</strong></header>
    <div class="record-body"><a class="record-photo" :href="`/products/${i.productId}`"><div class="product-image"><img :src="i.productImage" :alt="i.productName"></div></a><div><h3><a :href="`/products/${i.productId}`">{{i.productName}}</a></h3>
    <div class="record-total"><small>订单金额</small><strong>¥{{i.totalPrice/100}}</strong></div></div></div><div class="settle"><span>{{S[i.status]}}</span><a class="text-action" :href="`/orders/${i.orderSn}`">查看订单 →</a></div></article>
    <p v-if="!list.length" class="empty">这里暂时没有订单。</p></div>
    <button class="btn" :disabled="page<2" @click="page--">上一页</button><button class="btn" :disabled="list.length<10" @click="page++">下一页</button>
  </template>
</Rail></template>
