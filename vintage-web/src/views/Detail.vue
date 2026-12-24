<script setup>
import {ref,reactive,onMounted} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {goods,order,user} from '../api'
const route=useRoute(),router=useRouter(),d=ref(),addresses=ref([]),error=ref(''),busy=ref(false)
const f=reactive({productId:+route.params.id,deliveryType:1,addressId:null,place:'',message:''})
const C={5:'全新',4:'近全新',3:'九成新',2:'八成新',1:'七成及以下'},M={1:'面交',2:'邮寄',3:'面交 / 邮寄'}
const liked=ref(false),category=ref('')
async function like(){
  if(!localStorage.getItem('token'))return router.push('/login')
  await run(async()=>{await goods[liked.value?'unfavorite':'favorite'](f.productId);liked.value=!liked.value},'')
}
const shown=ref(''),tip=ref(''),reason=ref(''),reviews=ref([])
async function run(fn,ok){tip.value='';try{await fn();tip.value=ok}catch(e){tip.value=e.message}}
const report=()=>run(async()=>{await goods.report(f.productId,{reason:reason.value});reason.value=''},'举报已提交')
const yuan=v=>'¥'+(v/100).toFixed(2)
onMounted(async()=>{try{d.value=await goods.detail(f.productId);f.deliveryType=d.value.product.deliveryType===2?2:1;f.place=d.value.place||''
  order.reviews(d.value.product.sellerId).then(r=>reviews.value=r.list??r).catch(()=>{})
  goods.categories().then(c=>category.value=c.find(x=>x.id===d.value.product.categoryId)?.name||'').catch(()=>{})
  if(localStorage.getItem('token'))goods.favorites({page:1,pageSize:100}).then(r=>liked.value=r.list.some(p=>p.id===f.productId)).catch(()=>{})
  if(localStorage.getItem('token'))addresses.value=await user.addresses()}catch(e){error.value=e.message}})
async function buy(){
  if(!localStorage.getItem('token'))return router.push('/login')
  busy.value=true;error.value=''
  try{const o=await order.create(f);router.push('/orders/'+o.orderSn)}catch(e){error.value=e.message}finally{busy.value=false}
}
</script>
<template><main class="wrap">
  <p role="alert">{{error}}</p>
  <template v-if="d">
    <div class="meta"><a href="/products">商品目录</a>　/　商品详情</div>
    <div class="detail-grid"><figure class="detail-figure"><div class="detail-photo"><div class="product-image"><img :src="shown||d.product.coverImage" :alt="d.product.title"></div><span class="tag">{{C[d.product.conditionLevel]}}</span><button type="button" class="heart" aria-label="收藏商品" :aria-pressed="liked" @click="like">{{liked?'♥':'♡'}}</button></div>
    <figcaption><button v-for="(s,i) in d.detail?.images" :key="s" type="button" @click="shown=s">图 {{i+1}}</button></figcaption></figure>
    <section class="detail-panel"><div class="eyebrow">{{category}} / CAMPUS FINDS</div><h1>{{d.product.title}}</h1><div class="meta">{{d.views}} 次浏览</div>
    <div class="detail-price">¥{{d.product.price/100}}<del v-if="d.originalPrice>d.product.price" class="old">¥{{d.originalPrice/100}}</del><span v-if="d.originalPrice>d.product.price" class="discount">−{{Math.round((1-d.product.price/d.originalPrice)*100)}}%</span></div>
    <div class="facts"><div><small>商品状态</small>{{d.product.status===2?'在售':'暂不可购买'}}</div><div><small>交易方式</small>{{M[d.product.deliveryType]}}</div><div><small>{{d.product.deliveryType===2?'发货方式':'面交地点'}}</small>{{d.product.deliveryType===2?'快递邮寄':d.place}}</div></div>
    <details class="product-notes" open><summary>商品说明与使用痕迹</summary><p class="description">{{d.detail?.description}}</p></details>
    <div class="seller"><span class="avatar">{{d.seller?.nickname?.[0]}}</span><b>{{d.seller?.nickname}}</b><a :href="`/messages?to=${d.product.sellerId}&product=${f.productId}`">联系卖家 →</a></div>
    <form @submit.prevent="buy">
      <label v-if="d.product.deliveryType!==2"><input type="radio" v-model="f.deliveryType" :value="1">面交</label>
      <label v-if="d.product.deliveryType!==1"><input type="radio" v-model="f.deliveryType" :value="2">邮寄</label>
      <input v-if="f.deliveryType===1" v-model.trim="f.place" required maxlength="255" placeholder="面交地点">
      <select v-else v-model="f.addressId" required><option v-for="a in addresses" :key="a.id" :value="a.id">{{a.consignee}} {{a.addressDetail}}</option></select>
      <input v-model="f.message" maxlength="255" placeholder="给卖家留言">
      <button class="btn block" :disabled="busy||d.product.status!==2">{{d.product.status===2?`立即购买　¥${d.product.price/100}`:'暂不可购买'}}</button>
    </form><p class="hint">请在平台内沟通，面交时先验货。</p>
    
    <form @submit.prevent="report"><input v-model.trim="reason" required maxlength="255" placeholder="举报原因"><button>举报</button></form><p role="status">{{tip}}</p>
    </section></div><h2>卖家收到的评价</h2><p v-if="!reviews.length">还没有评价。</p><p v-for="r in reviews" :key="r.id">{{r.rating}} 分　{{r.content}}</p>
  </template>
</main></template>
