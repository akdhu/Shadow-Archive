<template>
  <div
    v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中..."
  >
    <div v-if="usedOrders.length === 0" class="empty-tip">暂无待使用订单</div>
    <order-item
      v-for="order in usedOrders"
      :key="order.orderNum"
      :order="order"
    />
  </div>
</template>

<script>
import sendRequest from "@/router/request";
import OrderItem from "@/routeComponents/orderItem.vue";

export default {
  name: "ToBeUsedOrder",
  components: { OrderItem },
  data() {
    return {
      loading: false,
      usedOrders: [],
    };
  },
  created() {
    this.loadUsed();
  },
  methods: {

    // {
    //   userId: Number,   // 用户ID
    //   status: 1         // 1 = 已支付未使用（待使用）
    // }
    // 响应数据模型：
    // [{ orderId, orderNum, title, coverUrl, date, time,
    //    hall, seats[], totalPrice, status }]
    loadUsed() {
      this.loading = true;
      sendRequest
        .post("order/toBeUsed", {
          userId: this.$authStore.userInfo && this.$authStore.userInfo.userId,
          status: 1, // 待使用
        })
        .then((res) => {
          this.usedOrders = res.data.order || [];
        })
        .catch(() => {
          this.usedOrders = [
            {
              orderId: 10001,
              orderNum: "00000000000000",
              title: "星际穿越",
              coverUrl: "https://picsum.photos/seed/order1/200/260",
              date: "2026-11-12",
              time: "19:30",
              hall: "巨幕厅",
              seats: ["A1", "A2"],
              totalPrice: "70.00",
              status: 1,
            },
          ];
        })
        .finally(() => {
          this.loading = false;
        });
    },
  },
};
</script>

<style scoped>
.empty-tip {
  color: #8a8484;
  text-align: center;
  padding: 40px 0;
}
</style>