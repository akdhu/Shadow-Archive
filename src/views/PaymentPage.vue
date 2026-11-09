<template>
  <div
    class="payment-container"
    v-loading="paying"
    element-loading-background="#000000"
    element-loading-text="支付处理中..."
  >
    <div class="payment-card">
      <!-- 顶部标题 -->
      <div class="payment-header">
        <span class="back-link" @click="goBack">← 返回</span>
        <h2 class="page-title">订单支付</h2>
      </div>

      <!-- 支付结果 -->
      <div v-if="paidSuccess" class="success-panel">
        <div class="success-icon">✓</div>
        <div class="success-title">支付成功</div>
        <div class="success-sub">订单号：{{ order.orderNum }}</div>
        <el-button class="primary-btn" @click="goHome">返回首页</el-button>
      </div>

      <template v-else>
        <!-- 订单信息 -->
        <div class="order-panel">
          <div class="order-filminfo">
            <img :src="order.filmCover" class="order-cover" />
            <div class="order-filmtext">
              <div class="order-title">{{ order.filmTitle }}</div>
              <div class="order-meta">
                {{ order.sessionTime }} · {{ order.sessionHall }}
              </div>
              <div class="order-seats">
                <el-tag v-for="s in order.seats" :key="s" class="seat-tag">{{
                  s
                }}</el-tag>
              </div>
            </div>
          </div>
          <div class="order-row">
            <span class="order-label">订单号</span>
            <span class="order-value">{{ order.orderNum }}</span>
          </div>
          <div class="order-row">
            <span class="order-label">订单金额</span>
            <span class="order-value order-amount"
              >￥{{ order.totalPrice }}</span
            >
          </div>
        </div>

        <!-- 支付方式选择 -->
        <div class="section-title">选择支付方式</div>
        <div class="pay-methods">
          <div
            v-for="m in payMethods"
            :key="m.value"
            class="pay-method"
            :class="{ active: selectedMethod === m.value }"
            @click="selectedMethod = m.value"
          >
            <span class="method-icon">{{ m.icon }}</span>
            <div class="method-text">
              <div class="method-name">{{ m.name }}</div>
             
              <div class="method-desc">{{ m.desc }}</div>
            </div>
            <span
              class="method-radio"
              :class="{ checked: selectedMethod === m.value }"
            ></span>
          </div>
        </div>

        <!-- 底部支付 -->
        <div class="pay-footer">
          <div class="pay-amount">
            <span class="pay-amount-label">应付</span>
            <span class="pay-amount-num">￥{{ order.totalPrice }}</span>
          </div>
          <el-button class="confirm-btn" :loading="paying" @click="confirmPay"
            >确认支付</el-button
          >
        </div>
      </template>
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";

export default {
  name: "PaymentPage",
  data() {
    return {
      paying: false,
      paidSuccess: false,
      selectedMethod: "wechat",

      payMethods: [
        {
          name: "微信支付",
          desc: "推荐使用微信扫码支付",
          value: "wechat",
          icon: "微",
        },
        { name: "支付宝", desc: "支付宝扫码支付", value: "alipay", icon: "支" },
        {
          name: "银行卡",
          desc: "支持各大银行储蓄卡/信用卡",
          value: "card",
          icon: "卡",
        },
      ],
      // 订单数据：由购票页跳转时通过 query 带入；若无 query 则使用假数据占位以便渲染
      order: {
        orderNum: "",
        orderId: "",
        filmTitle: "",
        filmCover: "",
        sessionTime: "",
        sessionHall: "",
        seats: [],
        totalPrice: "0.00",
      },
    };
  },
  watch: {
    // 只有已支付成功才保留支付状态，切换页面后重置
  },
  created() {
    // 从购票页跳转带来的 query 中恢复订单数据
    const {
      orderNum,
      orderId,
      filmTitle,
      filmCover,
      sessionTime,
      scheduleId,
      sessionHall,
      seats,
      totalPrice,
    } = this.$route.query;

    if (orderNum) {
      this.order = {
        orderNum,
        orderId: orderId || "",
        filmTitle: filmTitle || "",
        filmCover: filmCover || "",
        sessionTime: sessionTime || "",
        scheduleId: scheduleId || "",
        sessionHall: sessionHall || "",
        seats: seats ? JSON.parse(seats) : [],
        totalPrice: totalPrice || "0.00",
      };
    } else {
      // HACK 假数据
      this.order = {
        orderNum: "202611051200001234",
        orderId: 10001,
        filmTitle: "示例影片",
        filmCover: "https://picsum.photos/seed/film/200/260",
        sessionTime: "19:30",
        sessionHall: "巨幕厅",
        seats: ["A1", "A2"],
        totalPrice: "70.00",
      };
    }
  },
  methods: {
    // 请求体数据模型：
    // {
    //   userId: Number,        // 用户ID
    //   orderNum: String,      // 订单号
    //   scheduleId: Number,    // 电影场次ID
    //   payMethod: String,     // 支付方式
    //   seats: String[],       // 本次订单锁定的座位ID
    //   totalPrice: String     // 支付金额，
    // }
    // 响应数据模型（期望 res.data）：
    // {
    //   orderNum: String,      // 订单号
    //   status: Number         // 订单状态，如 1 = 已支付（后端同时将 seat.status 更新为已售）
    // }
    confirmPay() {
      if (this.order.seats.length === 0) {
        this.$message.warning("订单座位为空，请返回重新选择");
        this.goBack();
        return;
      }
      this.paying = true;
      // ===== 发送后端支付请求 =====

      sendRequest
        .post("order/pay", {
          userId: this.$authStore.userInfo && this.$authStore.userInfo.userId,
          orderNum: this.order.orderNum,
          scheduleId: this.order.scheduleId,
          payMethod: this.selectedMethod,
          seats: this.order.seats, // 携带座位数据，供后端锁定座位并更新座位状态
          totalPrice: this.order.totalPrice,
        })
        .then(() => {
          this.paidSuccess = true;
          this.$message.success("支付成功");
        })
        .catch(() => {
          this.$message.error("支付失败，请重试");
        })
        .finally(() => {
          this.paying = false;
        });
    },
    goBack() {
      this.$router.back();
    },
    goHome() {
      this.$router.push({ name: "Home" });
    },
  },
};
</script>

<style scoped>
.payment-container {
  min-height: 100vh;
  background-color: #000000;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 16px;
}

.payment-card {
  width: 680px;
  max-width: 100%;
  background-color: #1e1d1d;
  border: 1px solid #ff5640dc;
  border-radius: 12px;
  padding: 28px 32px;
  color: #ffffff;
}

.payment-header {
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

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: #ff5640;
  margin: 0;
}

/* 订单信息 */
.order-panel {
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 16px;
  margin-bottom: 8px;
}

.order-filminfo {
  display: flex;
  gap: 14px;
  margin-bottom: 16px;
}

.order-cover {
  width: 70px;
  height: 96px;
  object-fit: cover;
  border-radius: 6px;
  border: 1px solid #ff5640dc;
  flex-shrink: 0;
}

.order-filmtext {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.order-title {
  font-size: 18px;
  font-weight: 600;
}

.order-meta {
  color: #aaaaaa;
  font-size: 13px;
}

.order-seats {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.seat-tag {
  background-color: #000000;
  border-color: #ff5640;
  color: #ff5640;
}

.order-row {
  display: flex;
  justify-content: space-between;
  padding: 10px 0;
  border-top: 1px solid #3a3434;
  font-size: 14px;
}

.order-label {
  color: #aaaaaa;
}

.order-value {
  color: #ffffff;
}

.order-amount {
  color: #ff5640;
  font-weight: 700;
  font-size: 16px;
}

/* 支付方式 */
.section-title {
  font-size: 15px;
  color: #ff6666;
  margin: 20px 0 12px;
}

.pay-methods {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.pay-method {
  display: flex;
  align-items: center;
  gap: 14px;
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.pay-method:hover {
  border-color: #ff5640;
}

.pay-method.active {
  border-color: #ff5640;
  background-color: #2a1a1a;
}

.method-icon {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background-color: #ff5640;
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  flex-shrink: 0;
}

.method-text {
  flex: 1;
}

.method-name {
  font-size: 15px;
  font-weight: 600;
}

.method-desc {
  color: #888;
  font-size: 12px;
  margin-top: 2px;
}

.method-radio {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 2px solid #666;
  flex-shrink: 0;
  display: inline-block;
  position: relative;
}

.method-radio.checked {
  border-color: #ff5640;
}

.method-radio.checked::after {
  content: "";
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: #ff5640;
}

/* 底部支付 */
.pay-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 24px;
  padding-top: 18px;
  border-top: 1px solid #4a4242;
}

.pay-amount-label {
  color: #aaa;
}

.pay-amount-num {
  color: #ff5640;
  font-size: 26px;
  font-weight: 700;
  margin-left: 10px;
}

.confirm-btn {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
  padding: 12px 32px;
}

.confirm-btn:hover {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}

/* 支付成功 */
.success-panel {
  text-align: center;
  padding: 40px 0 30px;
}

.success-icon {
  width: 72px;
  height: 72px;
  margin: 0 auto 20px;
  border-radius: 50%;
  background-color: #ff5640;
  color: #ffffff;
  font-size: 40px;
  line-height: 72px;
}

.success-title {
  font-size: 22px;
  font-weight: 700;
  color: #ff5640;
}

.success-sub {
  color: #aaaaaa;
  font-size: 14px;
  margin: 12px 0 28px;
}

.primary-btn {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
}

.primary-btn:hover {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}

.payment-container >>> .el-loading-spinner .path {
  stroke: #ff5640 !important;
}

.payment-container >>> .el-loading-spinner .el-loading-text {
  color: #ff5640;
}
</style>