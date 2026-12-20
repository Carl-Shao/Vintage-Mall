document.addEventListener('DOMContentLoaded',()=>{
  const params=new URLSearchParams(location.search);
  const form=document.querySelector('#filterForm');
  const dialog=document.querySelector('#productFilters');
  const trigger=document.querySelector('#showFilters');
  const apply=document.querySelector('#applyFilters');
  const defaults=Object.fromEntries(new FormData(form));
  let selected={...defaults};

  function matches(filters){
    const ids=searchItems(params.get('q')||'',params.get('scope')).filter(i=>{
      const p=catalog[i];
      const band=p.price<=50?'1':p.price<=200?'2':'3';
      return (!params.get('cat')||p.category===params.get('cat')) &&
        (!params.get('sub')||p.subcategory===params.get('sub')) &&
        (!filters.condition||p.condition===filters.condition) &&
        (!filters.method||p.delivery.includes(filters.method)) &&
        (!filters.budget||band===filters.budget);
    });
    return ids.sort((a,b)=>{
      if(filters.sort==='price')return catalog[a].price-catalog[b].price;
      if(filters.sort==='high')return catalog[b].price-catalog[a].price;
      if(filters.sort==='hot')return catalog[b].views-catalog[a].views;
      return catalog[a].hours-catalog[b].hours;
    });
  }
  function render(){
    const ids=matches(selected);
    const context=params.get('sub')||params.get('cat')||params.get('q');
    document.querySelector('#resultCount').textContent=(context?context+' · ':'')+ids.length+' 件商品';
    document.querySelector('#productGrid').innerHTML=ids.map(i=>card(P[i],i)).join('') ||
      '<div class="empty">没有符合条件的商品。 <a href="products.html">浏览全部商品</a></div>';
  }
  function updatePreview(){apply.textContent='查看 '+matches(Object.fromEntries(new FormData(form))).length+' 件商品';}
  trigger.onclick=()=>{
    for(const [key,value] of Object.entries(selected))form.elements.namedItem(key).value=value;
    updatePreview();
    openPanel(dialog,trigger);
  };
  form.onchange=updatePreview;
  form.onreset=()=>queueMicrotask(updatePreview);
  apply.onclick=()=>{
    selected=Object.fromEntries(new FormData(form));
    render();
    closePanel(dialog);
  };
  render();
});
