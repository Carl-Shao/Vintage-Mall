const send=document.querySelector('#sendMessage');
if(send) send.onclick=()=>{
  const input=document.querySelector('.view-messages textarea');
  if(!input.value.trim()){input.focus();return;}
  const reply=document.createElement('p');
  reply.className='chat-reply';
  reply.textContent=input.value.trim();
  input.closest('.field').before(reply);
  input.value='';
  toast('消息已添加到演示对话');
};

const isLanding = document.body.classList.contains('view-index');
const masthead = document.querySelector('.studio-header');
function syncMasthead() {
  const progress = isLanding ? Math.max(0, 1 - window.scrollY / 170) : 0;
  masthead.style.setProperty('--expanded', progress.toFixed(3));
}
syncMasthead();
window.addEventListener('scroll',syncMasthead,{passive:true});
window.addEventListener('pageshow',syncMasthead);

function productsUrl(category, sub) {
  const params = new URLSearchParams();
  if (category && category !== '全部') params.set('cat',category);
  if (sub) params.set('sub',sub);
  return 'products.html' + (params.size ? '?' + params : '');
}
function categoryLink(label, category, sub) {
  const link = document.createElement('a');
  link.textContent = label;
  link.href = productsUrl(category,sub);
  return link;
}
const directory=document.querySelector('#directory');
const secondary=directory.querySelector('.secondary');
const trigger=document.querySelector('.menu-trigger');
const searchDialog=document.querySelector('#globalSearch');
function openPanel(dialog, opener) {
  dialog.showModal();
  document.body.classList.add('panel-open');
  opener.setAttribute('aria-expanded','true');
  dialog.onclose=()=>{
    document.body.classList.remove('panel-open');
    dialog.classList.remove('leaving');
    opener.setAttribute('aria-expanded','false');
    opener.focus();
  };
}
function closePanel(dialog) {
  if(dialog.classList.contains('leaving'))return;
  dialog.classList.add('leaving');
  setTimeout(()=>{if(dialog.open)dialog.close();},matchMedia('(prefers-reduced-motion:reduce)').matches?0:240);
}
for(const dialog of [directory,searchDialog,document.querySelector('#productFilters')].filter(Boolean)){
  dialog.querySelector('.close-panel').onclick=()=>closePanel(dialog);
  dialog.oncancel=e=>{e.preventDefault();closePanel(dialog);};
  dialog.onclick=e=>{
    if(e.target!==dialog)return;
    const box=dialog.getBoundingClientRect();
    if(e.clientX<box.left || e.clientX>box.right || e.clientY<box.top || e.clientY>box.bottom)closePanel(dialog);
  };
}
function resetSubmenu() {
  const active=directory.querySelector('[aria-expanded=true]');
  secondary.hidden=true;
  directory.classList.remove('has-sub');
  active?.setAttribute('aria-expanded','false');
  return active;
}
trigger.onclick=()=>{resetSubmenu();openPanel(directory,trigger);};
const choices=document.querySelector('#categoryChoices');
for(const cat of categories.slice(1)){
  const button=document.createElement('button');
  button.textContent=cat;
  button.setAttribute('aria-expanded','false');
  button.setAttribute('aria-controls','categoryLinks');
  button.onclick=()=>{
    resetSubmenu();
    button.setAttribute('aria-expanded','true');
    const links=document.querySelector('#categoryLinks');
    const entries=[...new Set(catalog.filter(p=>p.category===cat).map(p=>p.subcategory))];
    links.replaceChildren(categoryLink('全部'+cat,cat),...entries.map(name=>categoryLink(name,cat,name)));
    secondary.hidden=false;
    directory.classList.add('has-sub');
    links.firstElementChild.focus({preventScroll:true});
  };
  choices.append(button);
}
document.querySelector('#categoryBack').onclick=()=>resetSubmenu()?.focus();
const openSearch=document.querySelector('#openSearch');
openSearch.onclick=()=>{previewSearch();openPanel(searchDialog,openSearch);document.querySelector('#searchInput').focus();};
searchDialog.querySelector('form').onsubmit=e=>{
  e.preventDefault();
  const q=document.querySelector('#searchInput').value.trim();
  const params=new URLSearchParams();
  if(q)params.set('q',q);
  if(selectedScope==='saved')params.set('scope','saved');
  location.href='products.html'+(params.size?'?'+params:'');
};
if(isLanding){
  const gallery=document.querySelector('#campaigns');
  for(const entry of campaigns){
    const tile=document.createElement('article');
    tile.className='campaign';
    const hero=categoryLink('',entry.category);
    hero.className='campaign-image';
    hero.setAttribute('aria-label','浏览'+entry.category);
    const image=document.createElement('img');
    image.src=entry.image;image.alt='';
    hero.append(image);
    const title=categoryLink(entry.category,entry.category);
    title.className='campaign-label';
    tile.append(hero,title);
    gallery.append(tile);
  }
  const more=document.querySelector('#moreCategories nav');
  more.append(...categories.slice(1).filter(c=>!campaigns.some(x=>x.category===c)).map(c=>categoryLink(c,c)));
}

function searchItems(query,scope) {
  const text=query.trim().toLowerCase();
  const favorites=new Set(saved());
  return catalog.map((p,i)=>i).filter(i=>{
    const p=catalog[i];
    return (scope!=='saved'||favorites.has(i)) &&
      [p.title,p.category,p.subcategory,p.place].some(field=>field.toLowerCase().includes(text));
  });
}
let selectedScope=new URLSearchParams(location.search).get('scope')==='saved'?'saved':'all';
const lookupInput=document.querySelector('#searchInput');
lookupInput.value=new URLSearchParams(location.search).get('q') || '';
function previewSearch(){
  const query=lookupInput.value.trim();
  const ids=searchItems(query,selectedScope);
  if(!query)ids.sort((a,b)=>catalog[b].views-catalog[a].views);
  document.querySelectorAll('[data-scope]').forEach(b=>b.setAttribute('aria-pressed',String(b.dataset.scope===selectedScope)));
  document.querySelector('#lookupTitle').textContent=query?'匹配商品 · '+ids.length:selectedScope==='saved'?'已收藏商品':'热门商品';
  const grid=document.querySelector('#lookupGrid');
  grid.innerHTML=ids.slice(0,5).map(i=>card(P[i],i)).join('');
  if(!ids.length)grid.textContent=query?'没有找到匹配的商品。':'还没有收藏的商品。';
  document.querySelector('#lookupAll').hidden=!ids.length;
}
lookupInput.addEventListener('input',previewSearch);
document.querySelectorAll('[data-scope]').forEach(b=>b.onclick=()=>{selectedScope=b.dataset.scope;previewSearch();});
document.querySelector('#lookupAll').onclick=()=>searchDialog.querySelector('form').requestSubmit();
