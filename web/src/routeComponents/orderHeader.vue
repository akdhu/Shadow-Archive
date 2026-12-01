<template>
  <div class="order-header">
    <span class="back-link" @click="$emit('back')">← 返回</span>
    <div class="header-nav">
      <!-- 待支付：仅展示未支付订单 -->
      <span
        class="nav-item"
        :class="{ active: activeView === 'unpaid' }"
        @click="$emit('switch', 'unpaid')"
        >待支付</span
      >
      <!-- 待使用：仅展示已支付未使用订单（子组件） -->
      <span
        class="nav-item"
        :class="{ active: activeView === 'used' }"
        @click="$emit('switch', 'used')"
        >待使用</span
      >
      <!-- 历史订单：独立分类 -->
      <span
        class="nav-item"
        :class="{ active: activeView === 'history' }"
        @click="$emit('switch', 'history')"
        >历史订单</span
      >
    </div>
    <slot />
  </div>
</template>

<script>
export default {
  name: "OrderHeader",
  props: {
    // unpaid = 待支付（未支付），used = 待使用，history = 历史订单
    activeView: {
      type: String,
      default: "unpaid",
    },
  },
};
</script>

<style scoped>
.order-header {
  display: flex;
  align-items: center;
  margin-bottom: 24px;
  border-bottom: 1px solid #4a4242;
  padding-bottom: 16px;
}

.back-link {
  cursor: pointer;
  color: #ff6666;
  margin-right: 20px;
}

.back-link:hover {
  color: #ff5640;
}

.header-nav {
  display: flex;
  gap: 24px;
}

.nav-item {
  font-size: 18px;
  font-weight: 600;
  color: #8a8484;
  cursor: pointer;
  padding-bottom: 4px;
  transition: color 0.2s;
  user-select: none;
}

.nav-item:hover {
  color: #ffffff;
}

.nav-item.active {
  color: #ff5640;
  border-bottom: 2px solid #ff5640;
}
</style>