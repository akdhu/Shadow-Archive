<template>
  <div class="order-item">
    <!-- 右上角订单状态 -->
    <span class="order-status" :class="'status-' + order.status">{{
      statusText
    }}</span>
    <img :src="order.coverUrl" class="order-cover" />
    <div class="order-info">
      <div class="order-filmtitle">{{ order.title }}</div>
      <div class="order-meta">
        {{ order.time }} {{ order.hall }}<span v-if="order.date" class="order-date">{{ order.date }}</span>
      </div>
      <div class="order-seats">
        <el-tag size="mini" v-for="s in order.seats" :key="s" class="seat-tag">{{
          s
        }}</el-tag>
      </div>
      <div class="order-num">订单号：{{ order.orderNum }}</div>
    </div>
    <div class="order-right">
      <div class="order-price">￥{{ order.totalPrice }}</div>
      <el-button
        v-if="order.status === 0"
        class="pay-btn"
        type="danger"
        size="small"
        @click="$emit('pay', order)"
        >去支付</el-button
      >
    </div>
  </div>
</template>

<script>
export default {
  name: "OrderItem",
  props: {
    order: {
      type: Object,
      required: true,
    },
  },
  computed: {
    // 订单状态：0 = 未支付，1 = 已支付（待使用），其他 = 历史/已完成
    statusText() {
      switch (this.order.status) {
        case 0:
          return "待支付";
        case 1:
          return "待使用";
        case 2:
          return "已取消";
        case 3:
          return "已退款";
        case 4: 
          return "已失效";
        default:
          return "已完成";
      }
    },
  },
};
</script>

<style scoped>
.order-item {
  position: relative;
  display: flex;
  align-items: center;
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 16px;
}

/* 右上角订单状态：红色字体 */
.order-status {
  position: absolute;
  top: 12px;
  right: 12px;
  font-size: 14px;
  font-weight: 600;
  color: #ff5640;
}

.order-cover {
  width: 88px;
  height: 112px;
  border-radius: 6px;
  object-fit: cover;
  margin-right: 16px;
  flex-shrink: 0;
}

.order-info {
  flex: 1;
  min-width: 0;
}

.order-filmtitle {
  font-size: 16px;
  font-weight: 600;
  color: #ffffff;
  margin-bottom: 6px;
}

.order-meta {
  color: #8a8484;
  font-size: 13px;
  margin-bottom: 8px;
}

.order-date {
  margin-left: 8px;
  color: #6b6565;
}

.order-seats {
  margin-bottom: 8px;
}

.seat-tag {
  background-color: #2c2a2a;
  border-color: #ff5640;
  color: #ff5640;
  margin-right: 6px;
}

.order-num {
  color: #6b6565;
  font-size: 12px;
}

.order-right {
  text-align: right;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 12px;
}

.order-price {
  color: #ffffff;
  font-size: 18px;
  font-weight: 600;
}

.pay-btn {
  background-color: #ff5640;
  border-color: #ff5640;
}
</style>