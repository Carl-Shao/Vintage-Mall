<script setup>
import {ref,reactive,computed,watch,nextTick} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import anime from 'animejs'
import {goods} from '../api'
const route=useRoute(),router=useRouter(),list=ref([]),cats=ref({}),saved=reactive(new Set()),dlg=ref(),error=ref('')
const C={5:'全新',4:'近全新',3:'九成新',2:'八成新',1:'七成及以下'},M={1:'面交',2:'邮寄',3:'面交 / 邮寄'}
const blank={sort:'new',condition:'',budget:'',method:''},f=reactive({...blank})
const shown=computed(()=>{const r=list.value.filter(p=>(!f.condition||C[p.conditionLevel]===f.condition)&&(!f.method||M[p.deliveryType].includes(f.method))&&(!f.budget||(p.price<=5000?'1':p.price<=20000?'2':'3')===f.budget))
  return f.sort==='new'?r:[...r].sort((a,b)=>f.sort==='price'?a.price-b.price:b.price-a.price)})
async function load(){
  const {keyword,categoryId}=route.query;error.value=''
  try{list.value=(await goods.list({page:1,pageSize:100,...(keyword&&{keyword}),...(categoryId&&{categoryId})})).list
    cats.value=Object.fromEntries((await goods.categories()).map(c=>[c.id,c.name]))
    if(localStorage.getItem('token'))((await goods.favorites({page:1,pageSize:100})).list||[]).forEach(p=>saved.add(p.id))
  }catch(e){error.value=e.message}
  await nextTick()
  if(!matchMedia('(prefers-reduced-motion: reduce)').matches)anime({targets:'.product-card',opacity:[0,1],translateY:[24,0],delay:anime.stagger(50),easing:'easeOutExpo'})
}
async function fav(id){
  if(!localStorage.getItem('token'))return router.push('/login')
  try{if(saved.has(id)){await goods.unfavorite(id);saved.delete(id)}else{await goods.favorite(id);saved.add(id)}}catch(e){error.value=e.message}
}
watch(()=>route.query,load,{immediate:true})
</script>
<template><main class="wrap"><div class="listing-line"><span aria-live="polite">{{error||`${shown.length} 件商品`}}</span><button id="showFilters" @click="dlg.showModal()" aria-controls="productFilters" aria-haspopup="dialog">排序与筛选 <svg width="17" height="17" viewBox="0 0 20 20" fill="none" stroke="currentColor" aria-hidden="true"><path d="M2 5h16M2 14h16M7 2v6M13 11v6"/></svg></button></div>
<dialog ref="dlg" id="productFilters" aria-labelledby="filterHeading"><header><h2 id="filterHeading">筛选</h2><button class="close-panel" aria-label="关闭筛选">×</button></header><form id="filterForm" @reset.prevent="Object.assign(f,blank)"><details open><summary>排序</summary><div><label><input type="radio" name="sort" v-model="f.sort" value="new">最新发布</label><label><input type="radio" name="sort" v-model="f.sort" value="price">价格从低到高</label><label><input type="radio" name="sort" v-model="f.sort" value="high">价格从高到低</label></div></details><details><summary>商品成色</summary><div><label><input type="radio" name="condition" v-model="f.condition" value="">不限</label><label><input type="radio" name="condition" v-model="f.condition" value="全新">全新</label><label><input type="radio" name="condition" v-model="f.condition" value="近全新">近全新</label><label><input type="radio" name="condition" v-model="f.condition" value="九成新">九成新</label><label><input type="radio" name="condition" v-model="f.condition" value="八成新">八成新</label></div></details><details><summary>价格</summary><div><label><input type="radio" name="budget" v-model="f.budget" value="">不限</label><label><input type="radio" name="budget" v-model="f.budget" value="1">50 元及以下</label><label><input type="radio" name="budget" v-model="f.budget" value="2">51–200 元</label><label><input type="radio" name="budget" v-model="f.budget" value="3">200 元以上</label></div></details><details><summary>交易方式</summary><div><label><input type="radio" name="method" v-model="f.method" value="">不限</label><label><input type="radio" name="method" v-model="f.method" value="面交">支持面交</label><label><input type="radio" name="method" v-model="f.method" value="邮寄">支持邮寄</label></div></details><button type="reset">清除筛选</button></form><footer><button id="applyFilters" @click="dlg.close()">查看结果</button></footer></dialog><div id="productGrid" class="product-grid"><article v-for="p in shown" :key="p.id" class="product-card"><div class="photo"><a :href="`/products/${p.id}`"><div class="product-image"><img :src="p.coverImage" :alt="p.title"></div><span class="tag">{{C[p.conditionLevel]}}</span></a><button class="heart" aria-label="收藏商品" :aria-pressed="saved.has(p.id)" @click="fav(p.id)">{{saved.has(p.id)?'♥':'♡'}}</button></div>
<div class="product-info"><div class="card-kicker">{{cats[p.categoryId]}}</div><h3 class="product-title"><a :href="`/products/${p.id}`">{{p.title}}</a></h3><div class="price">¥{{p.price/100}}</div><div class="delivery">{{M[p.deliveryType]}}</div><div class="sellerline"><a :href="`/products/${p.id}`">查看商品 ↗</a></div></div></article></div></main></template>
