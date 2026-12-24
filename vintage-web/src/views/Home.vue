<script setup>
import {ref,computed,onMounted} from 'vue'
import {goods} from '../api'
// 首页固定的四张分类大图，与商品数据无关；替换 public/images/home-*.jpg 即可
const campaigns=[
  {name:'教科书',image:'/images/home-textbook.jpg'},
  {name:'服饰',image:'/images/home-fashion.jpg'},
  {name:'体育&户外',image:'/images/home-sports.jpg'},
  {name:'数码',image:'/images/home-digital.jpg'},
]
const cats=ref([]),more=ref()
const link=name=>{const c=cats.value.find(c=>c.name===name);return c?`/products?categoryId=${c.id}`:'/products'}
const rest=computed(()=>cats.value.filter(c=>!campaigns.some(x=>x.name===c.name)))
onMounted(async()=>{cats.value=await goods.categories().catch(()=>[])})
</script>
<template><main class="campaign-home">
<section class="campaign-grid" aria-label="本期分类"><article v-for="c in campaigns" :key="c.name" class="campaign"><a class="campaign-image" :href="link(c.name)" :aria-label="'浏览'+c.name"><img :src="c.image" alt=""></a><a class="campaign-label" :href="link(c.name)">{{c.name}}</a></article></section>
<a class="next-section" href="#moreCategories" aria-label="浏览更多分类" @click.prevent="more.scrollIntoView({behavior:'smooth'})">⌄</a>
<section id="moreCategories" ref="more"><h2>更多分类</h2><nav><a v-for="c in rest" :key="c.id" :href="`/products?categoryId=${c.id}`">{{c.name}}</a></nav><a class="all-link" href="/products">浏览全部商品 →</a></section>
</main></template>
