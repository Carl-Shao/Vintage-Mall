import App from './App.vue'
import Help from './views/Help.vue'
import Home from './views/Home.vue'
import {createApp} from 'vue'
import {createRouter,createWebHistory} from 'vue-router'
import './prototype.css'
import Products from './views/Products.vue'
import Login from './views/Login.vue'
import Addresses from './views/Addresses.vue'
import Sell from './views/Sell.vue'
import Me from './views/Me.vue'
import Messages from './views/Messages.vue'
import Admin from './views/Admin.vue'
import Detail from './views/Detail.vue'
import Orders from './views/Orders.vue'
const router=createRouter({history:createWebHistory(),routes:[{path:'/',component:Home,meta:{body:'view-index'}},{path:'/products',component:Products,meta:{body:'view-products'}},{path:'/help',component:Help,meta:{body:'view-help'}},{path:'/login',component:Login,meta:{body:'view-login'}},{path:'/register',component:Login,meta:{body:'view-login'}},{path:'/addresses',component:Addresses},{path:'/sell',component:Sell},{path:'/me',component:Me},{path:'/messages',component:Messages},{path:'/admin',component:Admin},{path:'/products/:id',component:Detail,meta:{body:'view-detail'}},{path:'/orders/:sn?',component:Orders}]})
const PRIVATE=/^\/(sell|orders|me|messages|addresses|admin)/
router.beforeEach(to=>{if(PRIVATE.test(to.path)&&!localStorage.getItem('token'))return{path:'/login',query:{next:to.fullPath}}})
addEventListener('error',e=>{const i=e.target
  if(i.tagName==='IMG'&&!i.dataset.failed){i.dataset.failed=1;i.src='data:image/svg+xml,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100"><rect width="100" height="100" fill="#eee"/><text x="50" y="53" font-size="8" text-anchor="middle" fill="#777">图片无法显示</text></svg>')}},true)
if(import.meta.env.MODE==='mock'){(await import('./mock')).install()}
router.afterEach(to=>{document.body.className=to.meta.body||''})
createApp(App).use(router).mount('#app')
