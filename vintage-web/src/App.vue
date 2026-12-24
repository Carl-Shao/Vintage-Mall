<script setup>
import {ref,computed,onMounted,onUnmounted} from 'vue'
import {useRouter} from 'vue-router'
import {goods,pending} from './api'
import {pageEnter,pageLeave,installMotion} from './motion'
const router=useRouter(),cats=ref([]),authed=ref(!!localStorage.getItem('token'))
let stopMotion
onMounted(async()=>{stopMotion=installMotion();try{cats.value=await goods.categories()}catch{}})
const close=()=>document.querySelectorAll('dialog[open]').forEach(d=>{
  d.classList.add('leaving')
  setTimeout(()=>{d.close();d.classList.remove('leaving');document.body.classList.remove('panel-open')},matchMedia('(prefers-reduced-motion:reduce)').matches?0:240)
})
const open=id=>{document.querySelector(id).showModal();document.body.classList.add('panel-open')}
const parent=ref(null),children=id=>cats.value.filter(c=>c.pid===id)
const query=ref(''),scope=ref('all'),pool=ref([])
const hits=computed(()=>pool.value.filter(p=>p.title.toLowerCase().includes(query.value.trim().toLowerCase())))
async function preview(s=scope.value){
  scope.value=s
  try{const d=await goods[s==='saved'?'favorites':'list']({page:1,pageSize:100});pool.value=d.list}catch{pool.value=[]}
}
const sync=()=>{const h=document.querySelector('.studio-header');h?.style.setProperty('--expanded',router.currentRoute.value.path==='/'?Math.max(0,1-scrollY/170).toFixed(3):0)}
router.afterEach(()=>{authed.value=!!localStorage.getItem('token');requestAnimationFrame(sync)})
onMounted(()=>{addEventListener('scroll',sync,{passive:true});sync()})
onUnmounted(()=>{removeEventListener('scroll',sync);stopMotion?.()})
function click(e){
  if(e.target.closest('.menu-trigger'))return open('#directory')
  if(e.target.closest('#openSearch')){preview();return open('#globalSearch')}
  if(e.target.closest('.close-panel')){e.preventDefault();return close()}
  const a=e.target.closest('a[href^="/"]')
  if(a&&!e.defaultPrevented&&!e.ctrlKey&&!e.metaKey){e.preventDefault();close();router.push(a.getAttribute('href'))}
}
function search(e){const q=new FormData(e.target).get('q');close();router.push({path:'/products',query:q?{keyword:q}:{}})}
</script>
<template><div @click="click"><div v-if="pending" class="loading-bar" role="progressbar" aria-label="加载中"></div><div class="utility-bar">校园闲置循环计划 · 同校好物，安心交易</div>
<header class="studio-header"><div class="studio-left"><button type="button" class="menu-trigger" aria-label="分类目录" aria-haspopup="dialog" aria-controls="directory"><svg aria-hidden="true" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.35" stroke-linecap="round" stroke-linejoin="round"><path d="M4 6h16M4 12h16M4 18h16"/></svg><span>菜单</span></button><button type="button" id="openSearch" aria-label="搜索商品" aria-haspopup="dialog"><svg aria-hidden="true" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.35" stroke-linecap="round" stroke-linejoin="round"><circle cx="10.5" cy="10.5" r="6.8"/><path d="m16 16 5 5"/></svg><span>搜索</span></button></div>
<a class="studio-brand" href="/">VINTAGE.CAMPUS</a>
<div class="studio-right"><a href="/sell" class="post-item" aria-label="发布商品">＋<span> 发布商品</span></a><a :href="authed?'/me':'/login'" :aria-label="authed?'我的账户':'登录与注册'" :title="authed?'我的账户':'登录与注册'"><svg aria-hidden="true" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.35" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="8" r="4"/><path d="M3 21v-2a8 8 0 0 1 16 0v2z"/><circle cx="20" cy="4" r="1"/></svg></a><a href="/orders" aria-label="交易订单" title="交易订单"><svg aria-hidden="true" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.35" stroke-linecap="round" stroke-linejoin="round"><path d="M4 8h16l1 13H3L4 8zM8 9V6a4 4 0 0 1 8 0v3"/></svg></a></div></header>
<dialog id="directory" :class="{'has-sub':parent}" class="nav-dialog" aria-label="分类目录"><div class="drawer-col primary"><div class="drawer-bar"><button class="close-panel" aria-label="关闭目录">×</button></div><div class="drawer-links"><a href="/products">全部商品</a><template v-for="c in cats.filter(c=>!c.pid)" :key="c.id"><button v-if="children(c.id).length" type="button" :aria-expanded="parent?.id===c.id" @click="parent=c">{{c.name}}</button><a v-else :href="`/products?categoryId=${c.id}`">{{c.name}}</a></template><a href="/addresses">收货地址</a><a href="/help">交易帮助</a><div class="menu-account"><a href="/me">我的账户</a><a href="/messages">站内消息</a><a href="/orders">交易订单</a><a href="/orders">历史订单</a><a href="/sell">发布商品</a><a href="/">交易帮助</a></div></div></div>
<div class="drawer-col secondary" v-if="parent"><div class="drawer-bar"><button id="categoryBack" type="button" @click="parent=null">‹ 返回分类</button></div><nav id="categoryLinks" aria-label="子分类"><a :href="`/products?categoryId=${parent.id}`">全部{{parent.name}}</a><a v-for="c in children(parent.id)" :key="c.id" :href="`/products?categoryId=${c.id}`">{{c.name}}</a></nav></div></dialog>
<dialog class="search-dialog" id="globalSearch" aria-label="搜索商品"><div class="lookup">
<header><label for="searchInput">你想找什么？</label><button class="close-panel">关闭</button></header>
<form role="search" @submit.prevent="search"><input type="search" id="searchInput" autocomplete="off" name="q" v-model="query" placeholder="搜索商品名称、分类或面交地点，例如：降噪耳机"><button aria-label="提交搜索">搜索</button></form>
<p>搜索范围</p><div class="scope-options"><button type="button" :aria-pressed="scope==='all'" @click="preview('all')">全部商品</button><button type="button" :aria-pressed="scope==='saved'" @click="preview('saved')">我的收藏</button></div>
<section><h2 id="lookupTitle">{{query.trim()?`匹配商品 · ${hits.length}`:scope==='saved'?'已收藏商品':'热门商品'}}</h2><div class="lookup-grid" id="lookupGrid"><article v-for="p in hits.slice(0,5)" :key="p.id" class="product-card"><div class="photo"><a :href="`/products/${p.id}`"><div class="product-image"><img :src="p.coverImage" :alt="p.title"></div></a></div><div class="product-info"><h3 class="product-title"><a :href="`/products/${p.id}`">{{p.title}}</a></h3><div class="price">¥{{p.price/100}}</div></div></article><p v-if="!hits.length">{{query.trim()?'没有找到匹配的商品。':scope==='saved'?'还没有收藏的商品。':'暂无商品。'}}</p></div><button v-if="hits.length" id="lookupAll" type="button" @click="query.trim()?$router.push({path:'/products',query:{keyword:query.trim()}}):$router.push(scope==='saved'?'/me':'/products');close()">查看全部</button></section>
</div></dialog><RouterView v-slot="{ Component, route }"><Transition mode="out-in" appear :css="false" @enter="pageEnter" @leave="pageLeave"><component :is="Component" :key="route.path"/></Transition></RouterView><footer class="directory-footer"><a class="wordmark" href="/">VINTAGE.CAMPUS</a><div class="foot-groups"><section><h3>逛集市</h3><a href="/products">全部商品</a><a href="/sell">发布商品</a></section><section><h3>交易服务</h3><a href="/orders">交易订单</a><a href="/orders">历史订单</a><a href="/messages">站内消息</a></section><section><h3>我的账户</h3><a href="/me">我的账户</a><a href="/login">登录与注册</a></section><section><h3>帮助中心</h3><a href="/help">交易帮助</a><a href="/help">举报与反馈</a></section></div></footer></div></template>
<style>
.loading-bar{position:fixed;top:0;left:0;right:0;height:2px;background:currentColor;z-index:99;transform-origin:left;animation:load 1.2s ease-in-out infinite}
@keyframes load{0%{transform:scaleX(0)}100%{transform:scaleX(1)}}
@media (prefers-reduced-motion:reduce){.loading-bar{animation:none}}
</style>
