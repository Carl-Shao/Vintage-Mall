<script setup>
import {ref,reactive,computed} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {user} from '../api'
const route=useRoute(),router=useRouter(),reg=computed(()=>route.path==='/register')
const f=reactive({username:'',password:'',nickname:'',mobile:''}),toast=ref(''),busy=ref(false)
function say(m){toast.value=m;setTimeout(()=>toast.value='',2400)}
async function submit(){
  busy.value=true
  try{
    if(reg.value)await user.register({...f,campusId:f.username})
    localStorage.setItem('token',await user.login({username:f.username,password:f.password}))
    const n=route.query.next
    router.push(typeof n==='string'&&n.startsWith('/')&&!n.startsWith('//')?n:'/')
  }catch(e){say(e.message)}finally{busy.value=false}
}
</script>
<template><main class="access-layout"><aside class="account-index"><span class="eyebrow">ACCOUNT</span><h2>我的校园账户</h2><nav><a href="/me">我的账户</a><a href="/orders">交易订单</a><a href="/orders">历史订单</a><a href="/messages">站内消息</a></nav></aside>
<section class="access-form"><div class="access-tabs"><button type="button" :aria-pressed="!reg" @click="router.replace('/login')">登录</button><button type="button" :aria-pressed="reg" @click="router.replace('/register')">注册</button></div>
<h1 id="accessTitle">{{reg?'加入校园集市':'欢迎回来'}}</h1><p id="accessIntro">{{reg?'注册后即可发布和购买闲置。':'登录后查看你的收藏、消息与订单。'}}</p>
<form v-if="!reg" id="login" @submit.prevent="submit"><label>手机号 / 学号<input v-model.trim="f.username" autocomplete="username" required placeholder="输入手机号或学号"></label><label>密码<input v-model="f.password" type="password" autocomplete="current-password" required placeholder="输入密码"></label><button class="btn block" :disabled="busy">登录 →</button><button type="button" class="sub-button" @click="say('找回密码功能待接入校园账号服务')">忘记密码？</button></form>
<form v-else id="register" @submit.prevent="submit"><label>手机号<input v-model.trim="f.mobile" type="tel" pattern="1[0-9]{10}" autocomplete="tel" required></label><div class="pair"><label>学号<input v-model.trim="f.username" required></label><label>昵称<input v-model.trim="f.nickname" required></label></div><label>设置密码<input v-model="f.password" type="password" autocomplete="new-password" required minlength="6" placeholder="至少 6 位"></label><label class="agree"><input type="checkbox" required>我已阅读<a href="/help">交易安全须知</a></label><button class="btn block" :disabled="busy">注册并登录 →</button></form>
<button type="button" class="sso" @click="say('校园统一身份认证待接入')">学校统一身份认证 ↗</button></section>
<div class="toast" :class="{show:toast}" role="status">{{toast}}</div></main></template>
