<script setup>
import Rail from '../Rail.vue'
import {ref,reactive,onMounted} from 'vue'
import {user,region} from '../api'
const list=ref([]),levels=ref([]),error=ref(''),editing=ref(null)
const blank={regionId:null,addressDetail:'',consignee:'',mobile:''},f=reactive({...blank})
async function run(fn){error.value='';try{await fn()}catch(e){error.value=e.message}}
const load=async()=>{list.value=await user.addresses()}
const pick=(i,id)=>run(async()=>{f.regionId=id;levels.value.length=i+1;const s=await region.sub(id);if(s.length)levels.value.push(s)})
function reset(a){editing.value=a?.id??null;Object.keys(blank).forEach(k=>f[k]=a?a[k]:blank[k])}
const save=()=>run(async()=>{await(editing.value?user.editAddress(editing.value,f):user.addAddress(f));reset();await load()})
onMounted(()=>run(async()=>{await load();levels.value=[await region.states()]}))
</script>
<template><Rail title="收货地址">
<p role="alert">{{error}}</p>
<p v-for="a in list" :key="a.id">{{a.consignee}} {{a.mobile}} {{a.addressDetail}}
<button class="btn" @click="reset(a)">编辑</button><button class="btn" @click="run(async()=>{await user.defaultAddress(a.id);await load()})">设为默认</button><button class="btn" @click="run(async()=>{await user.delAddress(a.id);await load()})">删除</button></p>
<form class="form-card" @submit.prevent="save">
<div class="field"><select v-for="(l,i) in levels" :key="i" @change="pick(i,+$event.target.value)"><option value="">选择地区</option><option v-for="r in l" :key="r.id" :value="r.id">{{r.name}}</option></select></div>
<div class="field"><input v-model.trim="f.consignee" required placeholder="收货人"></div><div class="field"><input v-model.trim="f.mobile" required placeholder="手机号"></div><div class="field"><input v-model.trim="f.addressDetail" required placeholder="详细地址"></div>
<button class="btn" :disabled="!f.regionId">{{editing?'保存修改':'添加地址'}}</button></form>
</Rail></template>
