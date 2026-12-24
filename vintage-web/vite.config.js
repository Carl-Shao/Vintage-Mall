import vue from '@vitejs/plugin-vue';export default{build:{target:'es2022'},plugins:[vue()],server:{proxy:{'^/(user|goods|prodorder|payment|region)/':{target:'http://localhost:8090',ws:true}}}}
