<template>
  <div
    v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中..."
  >
    <div v-if="historyOrders.length === 0 && !loading" class="empty-tip">
      暂无历史订单
    </div>
    <order-item
      v-for="order in historyOrders"
      :key="order.orderNum"
      :order="order"
    />
    <div v-if="!hasMore && historyOrders.length > 0" class="end-tip">
      已经到底啦
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";
import OrderItem from "@/routeComponents/orderItem.vue";

// 距离页面底部多少像素时触发下一页加载
const SCROLL_DISTANCE = 200;

export default {
  name: "OrderHistory",
  components: { OrderItem },
  data() {
    return {
      loading: false,
      historyOrders: [],
      // 游标：首次查询为空，后续使用后端返回的 nextCursor 进行分页
      nextCursor: undefined,
      // 后端通过 hasMore 字段判断是否还有下一页
      hasMore: true,
      scrollTimer: null,
    };
  },
  computed: {
    // 加载中或没有更多数据时停止触发加载
    disabled() {
      return this.loading || !this.hasMore;
    },
  },
  created() {
    this.fetchHistory(true);
  },
  mounted() {
    // 监听窗口滚动，触底加载更多
    window.addEventListener("scroll", this.handleScroll);
  },
  beforeDestroy() {
    window.removeEventListener("scroll", this.handleScroll);
    this.clearScrollTimer();
  },
  methods: {
    // {
    //   userId: Number,  // 用户ID
    //   cursor: String,   // 游标，仅非首屏时携带，后端响应中的 nextCursor
    // }
    // 响应数据模型：
    // { hasMore: Boolean,            // 是否还有下一页
    //   nextCursor: String,          // 下一页游标，无更多数据时为空
    //   order: [{ orderId, orderNum, title, coverUrl, date, time,
    //             hall, seats[], totalPrice, status }] }
    fetchHistory(reset) {
      if (this.loading) return;
      if (!reset && !this.hasMore) return;

      this.loading = true;
      const params = {
        userId: this.$authStore.userInfo && this.$authStore.userInfo.userId,
      };
      if (!reset && this.nextCursor) {
        params.cursor = this.nextCursor;
      }

      sendRequest
        .post("order/history", params)
        .then((res) => {
          const order = (res.data && res.data.order) || [];
          this.historyOrders = reset
            ? order
            : this.historyOrders.concat(order);
          this.nextCursor = res.data && res.data.nextCursor;
          // 以后端返回 hasMore
          this.hasMore = !!((res.data && res.data.hasMore) !== undefined
            ? res.data.hasMore
            : res.data.nextCursor);
        })
        .catch(() => {
          // 假数据
          if (reset) {
            this.historyOrders = [
              {
                orderId: 10003,
                orderNum: "202611010000003",
                title: "沙丘2",
                coverUrl: "https://picsum.photos/seed/order3/200/260",
                date: "2026-11-10",
                time: "20:00",
                hall: "普通厅",
                seats: ["C1", "C2"],
                totalPrice: "60.00",
                status: 2,
              },
            ];
            this.hasMore = false;
          }
        })
        .finally(() => {
          this.loading = false;
          // 若首屏内容不足以撑满整页，需要继续尝试加载下一页
          this.$nextTick(() => this.handleScroll());
        });
    },
    // 窗口滚动到接近底部时触发，加载下一页
    handleScroll() {
      if (this.disabled) return;

      // 阈值节流，避免滚动过程中频繁请求
      if (this.scrollTimer) return;
      this.scrollTimer = setTimeout(() => {
        this.clearScrollTimer();
        if (this.disabled) return;

        const scrollBottom = window.innerHeight + window.scrollY;
        if (
          document.documentElement.scrollHeight - scrollBottom <=
          SCROLL_DISTANCE
        ) {
          this.fetchHistory(false);
        }
      }, 100);
    },
    clearScrollTimer() {
      if (this.scrollTimer) {
        clearTimeout(this.scrollTimer);
        this.scrollTimer = null;
      }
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
.end-tip {
  color: #8a8484;
  text-align: center;
  padding: 16px 0;
}
</style>