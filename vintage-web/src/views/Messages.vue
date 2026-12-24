<script setup>
import Rail from '../Rail.vue'
import {ref,computed,onMounted,onUnmounted} from 'vue'
import {useRoute} from 'vue-router'
import {user} from '../api'
const route=useRoute(),all=ref([]),me=ref(),peer=ref(+route.query.to||null),product=ref(+route.query.product||null),text=ref(''),error=ref('')
let ws,timer,closed
const key=m=>m.senderId===me.value?m.receiverId:m.senderId
const peers=computed(()=>[...new Set(all.value.map(key))])
const thread=computed(()=>all.value.filter(m=>key(m)===peer.value).sort((a,b)=>new Date(a.gmtCreate)-new Date(b.gmtCreate)))
const last=x=>all.value.filter(m=>key(m)===x).sort((a,b)=>new Date(b.gmtCreate)-new Date(a.gmtCreate))[0]
function select(x){peer.value=x;product.value=last(x).productId}
async function load(){try{const d=await user.messages();all.value=d.list??d}catch(e){error.value=e.message}}
function connect(){
  if(import.meta.env.MODE==='mock')return
  ws=new WebSocket(`${location.protocol==='https:'?'wss':'ws'}://${location.host}/user/ws/messages?token=${encodeURIComponent(localStorage.getItem('token'))}`)
  ws.onmessage=load;ws.onclose=()=>{if(!closed)timer=setTimeout(()=>{connect();load()},3000)}
}
async function send(){try{await user.send({receiverId:peer.value,productId:product.value,content:text.value});text.value='';await load()}catch(e){error.value=e.message}}
onMounted(async()=>{try{me.value=(await user.self()).id;await load();connect()}catch(e){error.value=e.message}})
onUnmounted(()=>{closed=true;clearTimeout(timer);ws?.close()})
</script>
<template><Rail title="消息与沟通"><p class="meta">交易沟通留在平台内，重要信息有迹可循。</p><p role="alert">{{error}}</p>
<div class="form-card"><div v-for="x in peers" :key="x" class="conversation" role="button" tabindex="0" @click="select(x)" @keydown.enter="select(x)"><span class="avatar">{{String(x).slice(-1)}}</span><div><h3>用户 {{x}}</h3><p class="meta">{{last(x).content}}</p></div><span class="meta">{{new Date(last(x).gmtCreate).toLocaleDateString('zh-CN')}}</span></div>
<p v-if="!peer" class="empty">选择一个会话，或从商品页联系卖家。</p>
<template v-else><p v-for="m in thread" :key="m.id" :class="{'chat-reply':m.senderId===me}">{{m.content}}</p>
<form @submit.prevent="send"><div class="field"><label>发送消息</label><textarea v-model.trim="text" required></textarea></div><button class="btn">发送消息</button></form></template></div>
</Rail></template>
