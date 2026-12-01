<template>
  <div
    class="order-container"
    v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中..."
  >
    <div class="order-card">
      <!-- 头部选项组件（返回 + 待支付/待使用/历史订单切换） -->
      <order-header
        :active-view="currentView"
        @switch="switchView"
        @back="goBack"
      />

      <!-- 待支付视图：子组件仅查询未支付订单 -->
      <template v-if="currentView === 'unpaid'">
        <toBe-paid-order />
      </template>

      <!-- 待使用视图：子组件仅查询已支付未使用订单 -->
      <template v-else-if="currentView === 'used'">
        <toBe-used-order />
      </template>

      <!-- 历史订单视图：子组件仅查询历史订单 -->
      <template v-else>
        <order-history />
      </template>
    </div>
  </div>
</template>

<script>
import OrderHeader from "@/routeComponents/orderHeader.vue";
import ToBePaidOrder from "@/routeComponents/toBePaidOrder.vue";
import ToBeUsedOrder from "@/routeComponents/toBeUsedOrder.vue";
import OrderHistory from "@/routeComponents/orderHistory.vue";

export default {
  name: "MyOrder",
  components: { OrderHeader, ToBePaidOrder, ToBeUsedOrder, OrderHistory },
  data() {
    return {
      // 当前视图：unpaid = 待支付，used = 待使用，history = 历史订单
      currentView: "unpaid",
    };
  },
  methods: {
    // 切换「待支付」/「待使用」/「历史订单」视图
    // 各视图数据由对应的子组件（toBePaidOrder / toBeUsedOrder / orderHistory）自行查询加载
    switchView(view) {
      this.currentView = view;
    },
    goBack() {
      this.$router.back();
    },
  },
};
</script>

<style scoped>
.order-container {
  min-height: 100vh;
  background-color: #000000;
  display: flex;
  justify-content: center;
  padding: 40px 16px;
}

.order-card {
  width: 760px;
  max-width: 100%;
  background-color: #1e1d1d;
  border: 1px solid #ff5640dc;
  border-radius: 12px;
  padding: 28px 32px;
  color: #ffffff;
  min-height: 600px;
}
</style>