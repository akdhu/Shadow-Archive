<!--
  TextCarousel.vue —— 镂空文字轮播组件

  效果说明：
  - 底层是一张背景图（开发者可通过 bgImage 自定义）
  - 文字以外区域为全黑遮罩，盖住背景图
  - 文字为「镂空」效果，可透出下面的背景图（利用 mix-blend-mode: multiply 实现）
  - 文字边缘泛着淡淡的红光
  - 每过几秒，文字逐字（异步）显现并循环

  用法示例：
    <TextCarousel
      bg-image="/your-bg.jpg"
      text="AKDHU"
      :font-size="'clamp(48px, 12vw, 200px)'"
    />
-->
<template>
  <div class="text-carousel" :style="containerStyle">
    <!-- 背景图层 -->
    <div class="bg-layer" :style="bgStyle"></div>

    <!-- 黑色遮罩层 + 镂空文字（multiply 混合：黑=隐藏背景，白字=透出背景图，红光=边缘红光） -->
    <div class="mask-layer">
      <span
        v-for="(ch, i) in chars"
        :key="i"
        class="char"
        :style="charStyle(i)"
      >{{ ch === ' ' ? '\u00A0' : ch }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, watch } from 'vue'

const props = defineProps({
  // 要显示的文字
  text: { type: String, default: 'AKDHU' },
  // 背景图地址（开发者自定义）
  bgImage: { type: String, default: '' },
  // 容器尺寸
  width: { type: String, default: '100%' },
  height: { type: String, default: '100%' },
  // 文字样式
  fontSize: { type: String, default: 'clamp(25vw, 12vw, 200px)' },
  fontWeight: { type: [Number, String], default: 900 },
  fontFamily: {
    type: String,
    default: "'Arial Black', 'Helvetica Neue', Impact, Arial, sans-serif"
  },
  // 字间距
  letterSpacing: { type: String, default: '0.02em' },
  // 红光
  glowColor: { type: String, default: 'rgba(255, 60, 60, 0.9)' },
  glowBlur: { type: String, default: '50px' },
  // 动画时序（秒）
  stagger: { type: Number, default: 0.4 },   // 相邻字符出现的间隔
  revealDur: { type: Number, default: 0.8 },  // 单个字符显现时长
  hold: { type: Number, default: 2.6 },        // 全部显现后停留时长
  fadeOut: { type: Number, default: 0.6 },     // 消失时长
  gap: { type: Number, default: 0.6 },         // 下一轮开始前间隔
  loop: { type: Boolean, default: true },
  // 是否开启动画轮播；false 时文字静态常亮显示（不消失、不轮播）
  // 用法：<TextCarousel :animate="false" /> 关闭轮播
  animate: { type: Boolean, default: false }
})

const chars = computed(() => props.text.split(''))

// 一个完整循环的总时长
const totalCycle = computed(() => {
  const n = chars.value.length || 1
  const lastRevealEnd = (n - 1) * props.stagger + props.revealDur
  return lastRevealEnd + props.hold + props.fadeOut + props.gap
})

const containerStyle = computed(() => ({
  width: props.width,
  height: props.height
}))

const bgStyle = computed(() => ({
  backgroundImage: props.bgImage
    ? `url("${props.bgImage}")`
    : 'linear-gradient(135deg, #1a2a6c 0%, #b21f1f 50%, #fdbb2d 100%)',
  backgroundSize: 'cover',
  backgroundPosition: 'center',
  backgroundRepeat: 'no-repeat'
}))

// 为每个字符生成独立的 keyframes，实现「逐字异步显现 -> 停留 -> 逐字消失 -> 循环」
const keyframes = computed(() => {
  const n = chars.value.length || 1
  const T = totalCycle.value
  const lastRevealEnd = (n - 1) * props.stagger + props.revealDur
  const hideStart = lastRevealEnd + props.hold
  const hideEnd = hideStart + props.fadeOut
  const pct = (t) => Math.min(100, Math.max(0, (t / T) * 100)).toFixed(2)
  const glowOn = `0 0 ${props.glowBlur} ${props.glowColor}`
  const glowOff = `0 0 ${props.glowBlur} rgba(0,0,0,0)`

  const frames = []
  for (let i = 0; i < n; i++) {
    const start = i * props.stagger
    const end = start + props.revealDur
    frames.push(`
@keyframes tc-reveal-${i} {
  0%, ${pct(start)}% { color: #000; text-shadow: ${glowOff}; }
  ${pct(end)}% { color: #fff; text-shadow: ${glowOn}; }
  ${pct(hideStart)}% { color: #fff; text-shadow: ${glowOn}; }
  ${pct(hideEnd)}% { color: #000; text-shadow: ${glowOff}; }
  100% { color: #000; text-shadow: ${glowOff}; }
}`)
  }
  return frames.join('\n')
})

// 通过动态创建 <style> 元素注入 keyframes（避免 Vue 模板不允许 <style> 标签的问题）
const STYLE_ID = 'text-carousel-keyframes'
function injectKeyframes() {
  let el = document.getElementById(STYLE_ID)
  if (!el) {
    el = document.createElement('style')
    el.id = STYLE_ID
    document.head.appendChild(el)
  }
  el.textContent = keyframes.value
}
onMounted(injectKeyframes)
watch(keyframes, injectKeyframes)

function charStyle(i) {
  // animate=false 时关闭动画：文字静态常亮（白色 + 红光），不应用 keyframes
  if (!props.animate) {
    return {
      fontSize: props.fontSize,
      fontWeight: props.fontWeight,
      fontFamily: props.fontFamily,
      letterSpacing: props.letterSpacing,
      color: '#fff',
      textShadow: `0 0 ${props.glowBlur} ${props.glowColor}`,
      animationName: 'none'
    }
  }
  return {
    fontSize: props.fontSize,
    fontWeight: props.fontWeight,
    fontFamily: props.fontFamily,
    letterSpacing: props.letterSpacing,
    animationName: `tc-reveal-${i}`,
    animationDuration: `${totalCycle.value}s`,
    animationTimingFunction: 'ease-in-out',
    animationIterationCount: props.loop ? 'infinite' : '1',
    animationFillMode: 'forwards',
    color: '#000'
  }
}
</script>

<style scoped>
.text-carousel {
  position: relative;
  overflow: hidden;
  background: #000;
}

.bg-layer {
  position: absolute;
  inset: 0;
  z-index: 1;
}

/* 黑色遮罩层：黑色背景盖住整张背景图，通过 multiply 与下层混合
   黑色 -> 黑色（隐藏背景图），白色文字 -> 透出背景图，红光 -> 边缘红光 */
.mask-layer {
  position: absolute;
  inset: 0;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  white-space: nowrap;
  background: #000;
  mix-blend-mode: multiply;
}

.char {
  display: inline-block;
  line-height: 1;
  user-select: none;
}
</style>
