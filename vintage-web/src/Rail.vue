<script setup>
import {useRouter} from 'vue-router'
defineProps({title:String})
const router=useRouter()
function logout(){localStorage.removeItem('token');router.push('/login')}
</script>
<template><main class="desk-layout wrap"><aside class="section-rail"><small>VINTAGE.CAMPUS</small><h2>{{title}}</h2><nav>
<a href="/me">我的账户</a><a href="/orders">交易订单</a><a href="/messages">站内消息</a><a href="/addresses">收货地址</a><a href="/login" class="logout-link" @click.prevent="logout">退出登录</a></nav></aside>
<div class="desk-content"><div class="pagehead"><h1>{{title}}</h1></div><slot/></div></main></template>
