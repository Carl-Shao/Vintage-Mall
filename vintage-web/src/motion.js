import anime from 'animejs'

const REDUCE = '(prefers-reduced-motion: reduce)'
const prefersReduced = () => typeof window !== 'undefined' && typeof window.matchMedia === 'function' && window.matchMedia(REDUCE).matches

/* ---------- page transitions ---------- */
const pageTokens = new WeakMap()

function clearPageStyles(el) {
  el.style.removeProperty('opacity')
  el.style.removeProperty('transform')
  el.style.removeProperty('will-change')
  el.style.removeProperty('pointer-events')
}

function finishPage(el, token, done) {
  if (pageTokens.get(el) !== token) return
  clearPageStyles(el)
  done?.()
}

export function pageEnter(el, done) {
  if (!el) return done?.()
  if (prefersReduced()) {
    clearPageStyles(el)
    done?.()
    return
  }
  const token = (pageTokens.get(el) || 0) + 1
  pageTokens.set(el, token)
  anime.remove(el)
  el.style.opacity = '0'
  el.style.transform = 'translateY(16px)'
  el.style.willChange = 'opacity, transform'
  anime({
    targets: el,
    opacity: [0, 1],
    translateY: [16, 0],
    duration: 420,
    easing: 'easeOutExpo',
    complete: () => finishPage(el, token, done)
  })
}

export function pageLeave(el, done) {
  if (!el) return done?.()
  if (prefersReduced()) {
    done?.()
    return
  }
  pageTokens.set(el, (pageTokens.get(el) || 0) + 1)
  anime.remove(el)
  el.style.willChange = 'opacity, transform'
  el.style.pointerEvents = 'none'
  anime({
    targets: el,
    opacity: [1, 0],
    translateY: [0, -10],
    duration: 170,
    easing: 'easeInQuad',
    complete: () => {
      el.style.removeProperty('will-change')
      done?.()
    }
  })
}

/* ---------- button press / release / toggle feedback ---------- */
const CONTROL_SELECTOR = 'button, .btn, .chip, .heart, .post-item, .text-action, .menu-trigger, .sub-button, .sso, [role="button"], a.publish-cta'
const SWITCH_SELECTOR = '.order-tabs button, .access-tabs button, .scope-options button, .tabs button, .chip, .heart, [aria-pressed]'
const KEYBOARD_SELECTOR = 'button, .btn, [role="button"], input[type="button"], input[type="submit"]'

let controlTokens = new WeakMap()
let controlOriginal = new WeakMap()

function controlFrom(target) {
  if (!(target instanceof Element)) return null
  const el = target.closest(CONTROL_SELECTOR)
  if (!el) return null
  if (el.matches(':disabled, [aria-disabled="true"]')) return null
  if (el.closest('[data-anime="off"]')) return null
  return el
}

function rememberControl(el) {
  if (!controlOriginal.has(el)) controlOriginal.set(el, el.style.transform)
}

function restoreControl(el, token) {
  if (controlTokens.get(el) !== token) return
  const original = controlOriginal.get(el)
  if (original) el.style.transform = original
  else el.style.removeProperty('transform')
}

function startControl(el, build) {
  if (!el || prefersReduced()) return
  rememberControl(el)
  const token = (controlTokens.get(el) || 0) + 1
  controlTokens.set(el, token)
  anime.remove(el)
  build(() => restoreControl(el, token))
}

function pressControl(el) {
  startControl(el, () => {
    anime({
      targets: el,
      scale: 0.94,
      duration: 110,
      easing: 'easeOutQuad'
    })
  })
}

function releaseControl(el) {
  startControl(el, done => {
    anime({
      targets: el,
      scale: [0.94, 1],
      duration: 560,
      easing: 'easeOutElastic(1, .5)',
      complete: done
    })
  })
}

function popControl(el) {
  startControl(el, done => {
    anime.timeline({ targets: el, complete: done })
      .add({ scale: 1.045, translateY: -1, duration: 120, easing: 'easeOutQuad' })
      .add({ scale: [1.045, 1], translateY: [-1, 0], duration: 380, easing: 'easeOutElastic(1, .55)' })
  })
}

/* ---------- animated sliding ink for tab groups ---------- */
const TABS_SELECTOR = '.order-tabs, .access-tabs, .tabs'
let inkState = new WeakMap()

function ensureInk(container) {
  for (const child of container.children) {
    if (child.classList?.contains('anime-tab-ink')) return child
  }
  const ink = document.createElement('span')
  ink.className = 'anime-tab-ink'
  ink.setAttribute('aria-hidden', 'true')
  container.appendChild(ink)
  return ink
}

function syncTabs() {
  if (typeof document === 'undefined') return
  document.querySelectorAll(TABS_SELECTOR).forEach(container => {
    const ink = ensureInk(container)
    container.classList.add('anime-tabs')
    const prev = inkState.get(container)
    const active = container.querySelector('button[aria-pressed="true"], button.active, a.active')
    if (!active || !container.getClientRects().length || !active.getClientRects().length) {
      if (ink.style.opacity !== '0') {
        anime.remove(ink)
        ink.style.opacity = '0'
      }
      inkState.set(container, { visible: false })
      return
    }
    if (!active.offsetWidth) return
    const x = Math.round(active.offsetLeft * 100) / 100
    const w = Math.round(active.offsetWidth * 100) / 100
    if (prev?.visible && Math.abs(prev.x - x) < 0.5 && Math.abs(prev.w - w) < 0.5) return
    if (prefersReduced() || !prev?.visible) {
      anime.remove(ink)
      ink.style.width = `${w}px`
      ink.style.transform = `translateX(${x}px)`
      ink.style.opacity = '1'
    } else {
      anime.remove(ink)
      ink.style.opacity = '1'
      anime({
        targets: ink,
        translateX: x,
        width: w,
        duration: 300,
        easing: 'easeOutQuart'
      })
    }
    inkState.set(container, { x, w, visible: true })
  })
}

/* ---------- global installation ---------- */
let installed = false
let currentCleanup = null

export function installMotion() {
  if (typeof document === 'undefined') return () => {}
  if (installed) return currentCleanup || (() => {})
  installed = true
  controlTokens = new WeakMap()
  controlOriginal = new WeakMap()
  inkState = new WeakMap()

  const pointers = new Map()
  let syncRaf = 0

  const scheduleTabs = () => {
    if (!installed || syncRaf) return
    syncRaf = requestAnimationFrame(() => {
      syncRaf = 0
      syncTabs()
    })
  }

  const onPointerDown = e => {
    if (e.button !== 0) return
    const el = controlFrom(e.target)
    if (!el) return
    pointers.set(e.pointerId, el)
    pressControl(el)
  }
  const onPointerUp = e => {
    const el = pointers.get(e.pointerId)
    if (!el) return
    pointers.delete(e.pointerId)
    releaseControl(el)
  }
  const onKeyDown = e => {
    if (e.repeat || (e.key !== 'Enter' && e.key !== ' ')) return
    const target = e.target instanceof Element ? e.target : null
    if (!target || !target.matches(KEYBOARD_SELECTOR)) return
    const el = controlFrom(target)
    if (el) pressControl(el)
  }
  const onKeyUp = e => {
    if (e.key !== 'Enter' && e.key !== ' ') return
    const target = e.target instanceof Element ? e.target : null
    if (!target || !target.matches(KEYBOARD_SELECTOR)) return
    const el = controlFrom(target)
    if (el) releaseControl(el)
  }
  const onBlur = () => {
    pointers.forEach(el => releaseControl(el))
    pointers.clear()
  }
  const onClick = e => {
    const el = controlFrom(e.target)
    if (el && el.matches(SWITCH_SELECTOR)) popControl(el)
    scheduleTabs()
  }

  document.addEventListener('pointerdown', onPointerDown, { passive: true })
  document.addEventListener('pointerup', onPointerUp, { passive: true })
  document.addEventListener('pointercancel', onPointerUp, { passive: true })
  document.addEventListener('keydown', onKeyDown)
  document.addEventListener('keyup', onKeyUp)
  document.addEventListener('click', onClick, { passive: true })
  window.addEventListener('blur', onBlur)
  window.addEventListener('resize', scheduleTabs, { passive: true })

  const observer = new MutationObserver(() => scheduleTabs())
  observer.observe(document.body, {
    attributes: true,
    attributeFilter: ['class', 'aria-pressed', 'aria-current', 'hidden', 'open'],
    childList: true,
    subtree: true
  })

  const fontsReady = document.fonts?.ready
  if (fontsReady) fontsReady.then(scheduleTabs)
  scheduleTabs()

  currentCleanup = () => {
    if (!installed) return
    installed = false
    currentCleanup = null
    if (syncRaf) cancelAnimationFrame(syncRaf)
    document.removeEventListener('pointerdown', onPointerDown)
    document.removeEventListener('pointerup', onPointerUp)
    document.removeEventListener('pointercancel', onPointerUp)
    document.removeEventListener('keydown', onKeyDown)
    document.removeEventListener('keyup', onKeyUp)
    document.removeEventListener('click', onClick)
    window.removeEventListener('blur', onBlur)
    window.removeEventListener('resize', scheduleTabs)
    observer.disconnect()
    document.querySelectorAll('.anime-tab-ink').forEach(node => node.remove())
    document.querySelectorAll('.anime-tabs').forEach(node => node.classList.remove('anime-tabs'))
  }
  return currentCleanup
}
