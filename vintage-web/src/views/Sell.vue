<script setup>
import Rail from '../Rail.vue'
import {ref,reactive,computed,onMounted} from 'vue'
import {goods} from '../api'
const MAX_IMAGES=9,MAX_SIZE=10*1024*1024,ALLOWED=['image/jpeg','image/png','image/webp','image/gif']
const cats=ref([]),mine=ref([]),error=ref(''),images=ref([]),urlInput=ref(''),price=ref(''),freight=ref(0),editing=ref(null),dragging=ref(false),uploading=ref(0),fileInput=ref()
const blank={categoryId:null,title:'',conditionLevel:3,deliveryType:3,place:'',description:''},f=reactive({...blank})
const leafCats=computed(()=>cats.value.flatMap(c=>(c.children||[]).map(s=>({id:s.id,name:`${c.name} / ${s.name}`}))))
async function run(fn){error.value='';try{await fn()}catch(e){error.value=e.message}}
const load=async()=>{const d=await goods.mine({page:1,pageSize:50});mine.value=d.list??d}
const original=ref(''),face=ref(true),mail=ref(false)
const cents=v=>Math.round(v*100)
function reset(){editing.value=null;Object.assign(f,blank);images.value=[];urlInput.value='';price.value='';freight.value=0;original.value='';face.value=true;mail.value=false;if(fileInput.value)fileInput.value.value=''}
const edit=id=>run(async()=>{const d=await goods.detail(id),p=d.product;editing.value=id;Object.assign(f,{categoryId:p.categoryId,title:p.title,conditionLevel:p.conditionLevel,deliveryType:p.deliveryType,place:d.place||'',description:d.detail.description,originalPrice:d.originalPrice,regionId:d.regionId,extraAttrs:d.detail.extraAttrs});price.value=p.price/100;freight.value=p.freightFee/100;images.value=[...(d.detail.images||[])];urlInput.value='';original.value=d.originalPrice?d.originalPrice/100:'';face.value=p.deliveryType!==2;mail.value=p.deliveryType!==1})
const save=()=>run(async()=>{
  if(uploading.value)throw new Error('图片正在上传，请稍候…')
  const list=images.value.map(s=>s.trim()).filter(Boolean)
  if(!list.length||list.length>MAX_IMAGES)throw new Error('请上传 1 到 9 张商品图片')
  if(!face.value&&!mail.value)throw new Error('请至少选择一种交易方式')
  const body={...f,deliveryType:face.value&&mail.value?3:mail.value?2:1,originalPrice:original.value===''?null:cents(original.value),images:list,price:cents(price.value),freightFee:cents(freight.value)}
  await(editing.value?goods.edit(editing.value,body):goods.publish(body));reset();await load()})
const act=fn=>run(async()=>{await fn();await load()})
function pickFiles(){
  if(uploading.value)return
  if(images.value.length>=MAX_IMAGES){error.value='最多上传 9 张图片，请先删除部分图片';return}
  fileInput.value?.click()
}
function onPick(e){const files=e.target.files;uploadFiles(files);e.target.value=''}
function onDragOver(e){if(e.dataTransfer?.types?.includes('Files'))dragging.value=true}
function onDragLeave(e){if(!e.currentTarget.contains(e.relatedTarget))dragging.value=false}
function onDrop(e){dragging.value=false;uploadFiles(e.dataTransfer?.files||[])}
async function uploadFiles(fileList){
  error.value=''
  const files=[...fileList]
  if(!files.length)return
  if(images.value.length>=MAX_IMAGES){error.value='最多上传 9 张图片，请先删除部分图片';return}
  const room=MAX_IMAGES-images.value.length,accepted=[],problems=[]
  for(const file of files){
    if(accepted.length>=room){problems.push('最多上传 9 张图片，已忽略多余文件');break}
    if(!ALLOWED.includes(file.type)&&!/\.(jpe?g|png|webp|gif)$/i.test(file.name)){problems.push(`「${file.name}」格式不支持`);continue}
    if(file.size>MAX_SIZE){problems.push(`「${file.name}」超过 10MB`);continue}
    accepted.push(file)
  }
  if(problems.length)error.value=problems.join('；')
  for(const file of accepted){
    uploading.value++
    try{const url=await goods.upload(file);if(url)images.value.push(url)}catch(e){error.value=e.message}finally{uploading.value--}
  }
}
function addUrl(){
  const u=urlInput.value.trim()
  if(!u)return
  error.value=''
  if(images.value.length>=MAX_IMAGES){error.value='最多上传 9 张图片，请先删除部分图片';return}
  if(!/^(https?:\/\/|\/)/i.test(u)){error.value='图片链接需以 http(s):// 或 / 开头';return}
  images.value.push(u);urlInput.value=''
}
function setCover(i){const [p]=images.value.splice(i,1);images.value.unshift(p)}
function removeImage(i){images.value.splice(i,1)}
onMounted(()=>run(async()=>{cats.value=await goods.categories();await load()}))
</script>
<template><Rail title="发布一件好物">
<h1>{{editing?'编辑商品':'发布闲置'}}</h1><p role="alert">{{error}}</p>
<form id="publishForm" class="form-card" @submit.prevent="save"><div class="field"><label>商品标题 *</label><input v-model.trim="f.title" required maxlength="128" placeholder="例如：九成新 Sony 降噪耳机"></div>
<div class="form-grid"><div class="field"><label>商品分类 *</label><select v-model="f.categoryId" required><option :value="null" disabled>请选择二级分类</option><option v-for="c in leafCats" :key="c.id" :value="c.id">{{c.name}}</option></select></div><div class="field"><label>商品成色 *</label><select v-model="f.conditionLevel"><option v-for="(t,i) in ['全新','近全新','九成新','八成新','七成及以下']" :key="t" :value="5-i">{{t}}</option></select></div>
<div class="field"><label>原价（元）</label><input v-model="original" type="number" min="0" step="0.01"></div><div class="field"><label>转售价（元）*</label><input v-model="price" required type="number" min="0" step="0.01"></div></div>
<div class="field"><label>商品描述 *</label><textarea v-model="f.description" required maxlength="10000" placeholder="介绍购买时间、使用情况、瑕疵、配件等…"></textarea></div>
<div class="field"><label>商品图片 *</label>
<div class="image-uploader">
  <div class="upload-drop" :class="{dragging,full:images.length>=MAX_IMAGES}" role="button" tabindex="0" :aria-disabled="uploading>0||images.length>=MAX_IMAGES" @click="pickFiles" @keydown.enter.prevent="pickFiles" @keydown.space.prevent="pickFiles" @dragover.prevent="onDragOver" @dragleave.prevent="onDragLeave" @drop.prevent="onDrop">
    <strong>{{uploading?`正在上传 ${uploading} 张图片…`:images.length>=MAX_IMAGES?'已达到 9 张上限':'点击选择图片，或拖拽图片到这里'}}</strong>
    <span class="hint">支持 JPG / PNG / WebP / GIF，单张不超过 10MB，最多 9 张</span>
  </div>
  <input ref="fileInput" class="file-native" type="file" accept="image/jpeg,image/png,image/webp,image/gif" multiple @change="onPick">
  <div v-if="images.length" class="image-preview-grid">
    <figure v-for="(src,i) in images" :key="src+'-'+i" class="image-preview">
      <img :src="src" :alt="`商品图片 ${i+1}`">
      <span v-if="i===0" class="cover-badge">封面</span>
      <div class="image-preview-actions">
        <button v-if="i>0" type="button" @click="setCover(i)">设为封面</button>
        <button type="button" class="danger" @click="removeImage(i)">删除</button>
      </div>
    </figure>
  </div>
  <div class="image-url-row"><input v-model.trim="urlInput" type="text" placeholder="也可以粘贴图片链接" @keydown.enter.prevent="addUrl"><button type="button" class="btn light" @click="addUrl">添加链接</button></div>
  <span class="hint">第一张图片会作为商品封面，最多 9 张</span>
</div></div>
<div class="field"><label>支持交易方式 *</label><div class="checkrow"><label><input type="checkbox" v-model="face"> 校园面交</label><label><input type="checkbox" v-model="mail"> 快递邮寄</label></div></div>
<div v-if="mail" class="field"><label>运费（元）</label><input v-model="freight" type="number" min="0" step="0.01"></div>
<div class="field"><label>建议面交地点</label><input v-model="f.place" maxlength="128" placeholder="图书馆门口 / 宿舍楼下"></div>
<div class="notice">请确保商品来源合法、描述真实。平台禁止违禁品、虚假信息及校外商业广告。</div><button class="btn block" :disabled="uploading>0">{{uploading?'图片上传中…':editing?'保存修改 →':'提交并发布商品 →'}}</button><button v-if="editing" type="button" class="text-action" @click="reset">取消编辑</button></form>
<h2>我的商品</h2>
<p v-for="p in mine" :key="p.id">{{p.title}}　¥{{(p.price/100).toFixed(2)}}
<button class="btn" @click="edit(p.id)">编辑</button><button class="btn" @click="act(()=>goods.onshelf(p.id))">上架</button><button class="btn" @click="act(()=>goods.offshelf(p.id))">下架</button><button class="btn" @click="act(()=>goods.remove(p.id))">删除</button></p>
</Rail></template>
