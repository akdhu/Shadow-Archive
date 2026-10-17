<template>
  <div class="purchase-container" v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中...">
    <div class="purchase-card">
      <!-- 顶部标题 -->
      <div class="purchase-header">
        <span class="back-link" @click="goBack">← 返回</span>
        <h2 class="page-title">购票确认</h2>
      </div>

      <!-- 影片信息 -->
      <div class="film-panel">
        <img :src="film.cover_url" class="film-cover" />
        <div class="film-info">
          <div class="film-title">{{ film.title }}</div>
          <div class="film-meta">
            <span>{{ film.region }}</span>
            <span>{{ film.duration }} 分钟</span>
            <span>{{ film.release_year }}</span>
          </div>
          <div class="film-tags">
            <el-tag v-for="genre in film.genres" :key="genre" class="genre-tag">{{ genre }}</el-tag>
          </div>
          <div class="ticket-left">剩余票数：<span class="warn" :class="{ low: film.ticketCount < 10 }">{{ film.ticketCount }}</span></div>
        </div>
      </div>

      <!-- 购票表单 -->
      <div class="form-panel">
        <div class="form-row">
          <span class="form-label">单价</span>
          <span class="unit-price">￥{{ unitPrice }}</span>
        </div>
        <div class="form-row">
          <span class="form-label">数量</span>
          <el-input-number
            v-model="ticketNum"
            :min="1"
            :max="film.ticketCount || 5"
            :step="1"
            step-strictly
            controls-position="right"
          />
          <span class="limit-hint">每人限购 {{ film.ticketCount || 5 }} 张</span>
        </div>
        <el-divider></el-divider>
        <div class="total-row">
          <span class="form-label">合计</span>
          <span class="total-price">￥{{ totalPrice }}</span>
        </div>
      </div>

      <!-- 操作按钮 -->
      <div class="action-row">
        <el-button class="cancel-btn" @click="goBack">取消</el-button>
        <el-button class="confirm-btn" :loading="submitting" @click="buyTickets">确认购票</el-button>
      </div>
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";

export default {
  name: "PurchasePage",
  data() {
    return {
      loading: true,
      submitting: false,
      film: {},
      ticketNum: 1,
      // 单价：若影片接口未返回 price 字段，可在此手动指定
      unitPrice: 0,
    };
  },
  computed: {
    totalPrice() {
      return (this.unitPrice * this.ticketNum).toFixed(2);
    },
  },
  created() {
    const id = this.$route.query.id;
    if (!id) {
      this.$message.warning("缺少影片参数");
      this.goBack();
      return;
    }
    const filmStr = this.$route.query.film;
    if (filmStr) {
      // 优先使用详情页传入的影片信息，避免再次请求后端
      try {
        this.film = JSON.parse(filmStr) || {};
        this.unitPrice = this.film.price || this.unitPrice;
        this.loading = false;
        return;
      } catch (e) {
        // 解析失败则回退到后端请求
      }
    }
    this.loadFilm(id);
  },
  methods: {
    loadFilm(id) {
      sendRequest
        .get("/film/details", { params: { id } })
        .then((res) => {
          this.film = res.data || {};
          // 若影片接口提供了价格字段，取接口值；否则保留默认单价
          this.unitPrice = this.film.price || this.unitPrice;
        })
        .finally(() => {
          this.loading = false;
        });
    },
    buyTickets() {
      if (!this.film.ticketCount || this.ticketNum > this.film.ticketCount) {
        this.$message.error("余票不足，请减少购票数量");
        return;
      }
      this.submitting = true;
      // ===== 在这里发送后端购票请求 =====
      // TODO: 调用生成订单/购票接口
      this.$message.error("后端购票接口未配置，请在此处调用");
      this.submitting = false;
    },
    goBack() {
      this.$router.back();
    },
  },
};
</script>

<style scoped>
.purchase-container {
  min-height: 100vh;
  background-color: #000000;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px 16px;
}

.purchase-card {
  width: 720px;
  max-width: 100%;
  background-color: #1e1d1d;
  border: 1px solid #ff5640dc;
  border-radius: 12px;
  padding: 28px 32px;
  color: #ffffff;
}

.purchase-header {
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

.film-panel {
  display: flex;
  gap: 20px;
  margin-bottom: 24px;
}

.film-cover {
  width: 140px;
  height: 186px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid #ff5640dc;
  flex-shrink: 0;
}

.film-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.film-title {
  font-size: 22px;
  font-weight: 600;
}

.film-meta {
  color: #aaaaaa;
  font-size: 14px;
  display: flex;
  gap: 16px;
}

.genre-tag {
  margin-right: 6px;
  background-color: #000000;
  border-color: #ff5640;
  color: #ffffff;
}

.ticket-left {
  font-size: 14px;
  color: #aaaaaa;
}

.ticket-left .warn {
  color: #4caf50;
  font-weight: 600;
}

.ticket-left .warn.low {
  color: #ff5640;
}

.form-panel {
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 20px;
}

.form-row {
  display: flex;
  align-items: center;
  margin-bottom: 18px;
}

.form-row:last-of-type {
  margin-bottom: 0;
}

.form-label {
  width: 60px;
  color: #aaa;
  font-size: 14px;
}

.unit-price {
  color: #ffffff;
  font-size: 16px;
}

.limit-hint {
  margin-left: 12px;
  color: #888888;
  font-size: 12px;
}

.form-row >>> .el-input-number__decrease,
.form-row >>> .el-input-number__increase {
  background-color: #1e1d1d;
  border-color: #ff5640;
  color: #ffffff;
}

.form-row >>> .el-input-number__decrease:hover,
.form-row >>> .el-input-number__increase:hover {
  color: #ff5640;
}

.form-row >>> .el-input-number {
  background-color: #1e1d1d;
  border: 1px solid #ff5640;
}

.form-row >>> .el-input-number .el-input__inner {
  background-color: #1e1d1d;
  color: #ffffff;
}

.total-row {
  display: flex;
  align-items: center;
  justify-content: flex-end;
}

.total-price {
  color: #ff5640;
  font-size: 24px;
  font-weight: 700;
}

.el-divider {
  background-color: #4a4242;
  margin: 16px 0;
}

.action-row {
  display: flex;
  justify-content: flex-end;
  gap: 16px;
  margin-top: 24px;
}

.cancel-btn {
  background-color: #000000;
  color: #ff6666;
  border: 1px solid #ff5640;
}

.cancel-btn:hover {
  background-color: #1e1d1d;
  color: #ffffff;
  border-color: #ff5640;
}

.confirm-btn {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
}

.confirm-btn:hover {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}

.purchase-container >>> .el-loading-spinner .path {
  stroke: #ff5640 !important;
}

.purchase-container >>> .el-loading-spinner .el-loading-text {
  color: #ff5640;
}
</style>