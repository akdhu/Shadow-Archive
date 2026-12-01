<template>
  <div
    v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中..."
  >
    <div v-if="unpaidOrders.length === 0" class="empty-tip">
      暂无待支付订单
    </div>
    <order-item
      v-for="order in unpaidOrders"
      :key="order.orderNum"
      :order="order"
      @pay="gotoPay"
    />
  </div>
</template>

<script>
import sendRequest from "@/router/request";
import OrderItem from "@/routeComponents/orderItem.vue";

export default {
  name: "ToBePaidOrder",
  components: { OrderItem },
  data() {
    return {
      loading: false,
      unpaidOrders: [],
    };
  },
  created() {
    this.loadUnpaid();
  },
  methods: {
    // {
    //   userId: Number,   // 用户ID
    //   status: 0         // 0 = 待支付
    // }
    // 响应数据模型：
    // [{ orderId, orderNum, title, coverUrl, date, time,
    //    hall, seats[], totalPrice, status }]
    loadUnpaid() {
      this.loading = true;
      sendRequest
        .post("order/unpaid", {
          userId: this.$authStore.userInfo && this.$authStore.userInfo.userId,
          status: 0, // 待支付
        })
        .then((res) => {
          this.unpaidOrders = res.data.order || [];
        })
        .catch(() => {
        // 假数据
          this.unpaidOrders = [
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
              status: 0,
            },
          ];
        })
        .finally(() => {
          this.loading = false;
        });
    },
    // 未支付订单点击去支付：跳转支付页
    gotoPay(order) {
      this.$router.push({
        path: "/paymentPage",
        query: {
          orderNum: order.orderNum,
          orderId: order.orderId,
          filmTitle: order.title,
          filmCover: order.coverUrl,
          sessionTime: (order.date ? order.date + " " : "") + order.time,
          sessionHall: order.hall,
          seats: JSON.stringify(order.seats),
          totalPrice: order.totalPrice,
        },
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