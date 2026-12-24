<script setup>
import Rail from '../Rail.vue'
import {ref,reactive,onMounted} from 'vue'
import {user,goods,order} from '../api'
const tab=ref('fav'),list=ref([]),msg=ref(''),f=reactive({nickname:'',avatar:'',campusId:null}),pw=reactive({oldPassword:'',newPassword:''})
async function run(fn,ok){msg.value='';try{await fn();msg.value=ok||''}catch(e){msg.value=e.message}}
const me=ref({}),published=ref(0),done=ref(0)
onMounted(async()=>{try{me.value=await user.self()
  published.value=(await goods.mine({page:1,pageSize:100})).list.length
  const q={page:1,pageSize:100,status:401};done.value=(await order.bought(q)).list.length+(await order.sold(q)).list.length}catch(e){msg.value=e.message}})
const show=t=>run(async()=>{tab.value=t;list.value=[]
  if(t==='info'){const s=await user.self();Object.keys(f).forEach(k=>f[k]=s[k])}
  else{const d=await goods[t==='fav'?'favorites':'footprints']({page:1,pageSize:50});list.value=d.list??d}})
const remove=i=>run(async()=>{await(tab.value==='fav'?goods.unfavorite(i.id):goods.delFootprint(i.id??i.productId));await show(tab.value)})
onMounted(()=>show('fav'))
</script>
<template><Rail title="我的小天地">
<div class="profile-top"><span class="avatar">{{me.nickname?.[0]}}</span><div><h2>{{me.nickname}}你好</h2><div class="meta">校园集市用户</div></div><div class="profile-stats"><div><strong>{{published}}</strong><span>我的发布</span></div><div><strong>{{done}}</strong><span>完成交易</span></div></div></div>
<div class="tabs"><a href="/sell">发布</a><a href="/orders">购买</a><button :class="{active:tab==='fav'}" @click="show('fav')">收藏</button><button :class="{active:tab==='foot'}" @click="show('foot')">足迹</button><button :class="{active:tab==='info'}" @click="show('info')">个人资料</button></div>
<p role="status">{{msg}}</p>
<template v-if="tab==='info'">
<form class="form-card" @submit.prevent="run(()=>user.update(f),'资料已保存')"><div class="field"><input v-model.trim="f.nickname" required placeholder="昵称"></div><div class="field"><input v-model.trim="f.avatar" placeholder="头像链接"></div><div class="field"><input v-model.number="f.campusId" type="number" placeholder="校区编号"></div><button class="btn">保存资料</button></form>
<form class="form-card" @submit.prevent="run(()=>user.password(pw),'密码已修改')"><div class="field"><input v-model="pw.oldPassword" type="password" required placeholder="原密码"></div><div class="field"><input v-model="pw.newPassword" type="password" required placeholder="新密码"></div><button class="btn">修改密码</button></form></template>
<template v-else><p v-if="!list.length">暂无记录。</p>
<p v-for="i in list" :key="i.id??i.productId"><RouterLink :to="'/products/'+(i.productId??i.id)">{{i.title??`商品 ${i.productId}`}}</RouterLink> <button class="btn" @click="remove(i)">移除</button></p></template>
</Rail></template>
