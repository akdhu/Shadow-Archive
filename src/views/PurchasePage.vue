<template>
  <div
    class="purchase-container"
    v-loading="loading"
    element-loading-background="#000000"
    element-loading-text="加载中..."
  >
    <div class="purchase-card">
      <!-- 顶部标题 -->
      <div class="purchase-header">
        <span class="back-link" @click="goBack">← 返回</span>
        <h2 class="page-title">选座购票</h2>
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
            <el-tag
              v-for="genre in film.genres"
              :key="genre"
              class="genre-tag"
              >{{ genre }}</el-tag
            >
          </div>
        </div>
      </div>

      <!-- 场次选择 -->
      <div class="section-title">选择场次</div>
      <div class="session-list">
        <div
          v-for="s in sessions"
          :key="s.id"
          class="session-item"
          :class="{ active: currentSession && currentSession.id === s.id }"
          @click="selectSession(s)"
        >
          <div class="session-time">
            {{ s.time }} <span class="session-hall">{{ s.hall }}</span>
          </div>
          <div class="session-price">￥{{ s.price }}</div>
          <div class="session-left">余 {{ availableCount(s.seatMap) }} 座</div>
        </div>
      </div>

      <!-- 选座 -->
      <div class="section-title">
        选择座位<span class="section-tip"
          >（每人限选 {{ maxSelect }} 个座位）</span
        >
      </div>
      <seat-picker
        v-if="currentSession"
        :layout="currentSession.seatMap"
        :max="maxSelect"
        v-model="selectedSeats"
      />
      <div v-else class="no-session">请先选择场次</div>

      <!-- 底部结算 -->
      <div class="checkout-bar">
        <div class="checkout-seats">
          <span class="checkout-label">已选：</span>
          <el-tag
            v-for="s in selectedSeats"
            :key="s"
            class="sel-tag"
            closable
            @close="removeSeat(s)"
            >{{ s }}</el-tag
          >
          <span v-if="selectedSeats.length === 0" class="checkout-empty"
            >尚未选择座位</span
          >
        </div>
        <div class="checkout-right">
          <span class="total-label">合计</span>
          <span class="total-price">￥{{ totalPrice }}</span>
          <el-button
            class="confirm-btn"
            :loading="submitting"
            :disabled="selectedSeats.length === 0"
            @click="buyTickets"
            >确认购票</el-button
          >
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";
import SeatPicker from "@/components/seatPicker.vue";

export default {
  name: "PurchasePage",
  components: { SeatPicker },
  data() {
    return {
      loading: true,
      submitting: false,
      film: {},
      maxSelect: 6,
      currentSession: null,
      selectedSeats: [], // 选中的座位ID数组
      // TODO 场次数据：真实项目中应从后端接口获取，这里用示例数据
      sessions: [],
    };
  },
  computed: {
    totalPrice() {
      if (!this.currentSession) return "0.00";
      return (this.currentSession.price * this.selectedSeats.length).toFixed(2);
    },
  },
  created() {
    const id = this.$route.query.id;
    if (!id) {
      this.$message.warning("缺少影片参数");
      this.goBack();
      return;
    }
    this.loadFilm(id);
    // TODO 从后端拉取Session数据
    this.loadSessions();
  },
  methods: {
    loadFilm(id) {
      const filmStr = this.$route.query.film;
      if (filmStr) {
        // 优先使用详情页传入的影片信息，避免再次请求后端
        try {
          this.film = JSON.parse(filmStr) || {};
          this.loading = false;
          return;
        } catch (e) {
          // 解析失败则回退到后端请求
        }
      }
      sendRequest
        .get("/film/details", { params: { id } })
        .then((res) => {
          this.film = res.data || {};
        })
        .finally(() => {
          this.loading = false;
        });
    },

    // HACK:暂用固定统一的一张座位图，多个场次共用同一份数据，方便先跑通界面
    loadSessions() {
      // TODO 从后端拉取影院数据
      this.sessions = [
        { id: 1, time: "10:00", hall: "巨幕厅", price: 35, seatMap: SEAT_MAP },
        { id: 2, time: "14:30", hall: "杜比厅", price: 42, seatMap: SEAT_MAP },
        { id: 3, time: "19:20", hall: "4DX厅", price: 55, seatMap: SEAT_MAP },
        { id: 4, time: "19:25", hall: "4DX厅", price: 55, seatMap: SEAT_MAP },
      ];
    },
    selectSession(s) {
      if (this.currentSession && this.currentSession.id !== s.id) {
        this.selectedSeats = [];
      }
      this.currentSession = s;
    },
    // 统计某座位图中可选座位数
    availableCount(seatMap) {
      if (!seatMap) return 0;
      let count = 0;
      seatMap.forEach((row) => {
        row.seats.forEach((seat) => {
          if (seat && seat.status === 0) count++;
        });
      });
      return count;
    },
    removeSeat(seatId) {
      this.selectedSeats = this.selectedSeats.filter((id) => id !== seatId);
    },
    buyTickets() {
      if (this.selectedSeats.length === 0) {
        this.$message.warning("请先选择座位");
        return;
      }
      this.submitting = true;
      // ===== 在这里发送后端购票/下单请求 =====
      sendRequest
        .post("order/pay", {
          userId: this.$authStore.userInfo && this.$authStore.userInfo.userId,
          filmId: this.$route.query.id,
          sessionId: this.currentSession.id,
          seats: this.selectedSeats,
          totalPrice: this.totalPrice,
        })
        .then((res) => {
          this.$message.success("购票成功");
          this.$router.back();
        })
        .catch(() => {
          this.$message.error("购票失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
    goBack() {
      this.$router.back();
    },
  },
};

// ============TODO 固定假数据：座位图 ============
// 待后续接入后端接口，用返回值替换 SEAT_MAP 即可。
// 排(纵向/Y轴)：A~F；每排座号(横向/X轴)：1~10。
// status: 0 可选, 1 已售。
// 数据模型 [{ name:'A', seats:[{id:'A1',status:0}, null, ...] }]
const SEAT_MAP = [
  {
    name: "A",
    seats: [
      { id: "A1", status: 0 },
      { id: "A2", status: 0 },
      { id: "A3", status: 0 },
      { id: "A4", status: 0 },
      { id: "A5", status: 0 },
      { id: "A6", status: 0 },
      { id: "A7", status: 0 },
      { id: "A8", status: 0 },
      { id: "A9", status: 0 },
      { id: "A10", status: 0 },
    ],
  },
  {
    name: "B",
    seats: [
      { id: "B1", status: 0 },
      { id: "B2", status: 0 },
      { id: "B3", status: 0 },
      null,
      null,
      { id: "B6", status: 0 },
      { id: "B7", status: 0 },
      { id: "B8", status: 0 },
      { id: "B9", status: 0 },
      { id: "B10", status: 0 },
      { id: "B11", status: 0 },
      { id: "B12", status: 0 },
    ],
  },
];
// const SEAT_MAP = (() => {
//   const rowChars = "ABCDEFG"; // 排
//   const colCount = 10; // 每排座位数
//   // 固定已售座位，保证每次刷新排版一致
//   const soldSet = new Set([
//     "A3",
//     "A4",
//     "B6",
//     "C2",
//     "C9",
//     "D5",
//     "E1",
//     "E8",
//     "F4",
//     "F7",
//   ]);
//   const rows = [];
//   for (let r = 0; r < rowChars.length; r++) {
//     const name = rowChars[r];
//     const seats = [];
//     for (let c = 1; c <= colCount; c++) {
//       // 第 6 列留出过道
//       if (c === 6) {
//         seats.push(null);
//         continue;
//       }
//       // 渲染座位数据
//       seats.push({
//         id: name + c,
//         status: soldSet.has(name + c) ? 1 : 0,
//       });
//     }
//     rows.push({ name, seats });
//   }
//   return rows;
// })();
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
  width: 760px;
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
  width: 120px;
  height: 160px;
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

.section-title {
  font-size: 15px;
  color: #ff6666;
  margin: 20px 0 12px;
}

.section-tip {
  font-weight: normal;
  color: #888;
  font-size: 12px;
}

.session-list {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.session-item {
  flex: 1;
  min-width: 150px;
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.session-item:hover {
  border-color: #ff5640;
}

.session-item.active {
  border-color: #ff5640;
  background-color: #2a1a1a;
}

.session-time {
  font-size: 16px;
  font-weight: 600;
}

.session-hall {
  font-size: 12px;
  font-weight: normal;
  color: #aaa;
  margin-left: 6px;
}

.session-price {
  color: #ff5640;
  margin: 8px 0 4px;
  font-size: 15px;
}

.session-left {
  color: #888;
  font-size: 12px;
}

.no-session {
  color: #888;
  text-align: center;
  padding: 30px 0;
  border: 1px dashed #4a4242;
  border-radius: 8px;
}

.checkout-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 24px;
  padding-top: 18px;
  border-top: 1px solid #4a4242;
  flex-wrap: wrap;
}

.checkout-seats {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  flex: 1;
}

.checkout-label {
  color: #aaa;
  font-size: 14px;
}

.sel-tag {
  background-color: #000000;
  border-color: #ff5640;
  color: #ff5640;
}

.checkout-empty {
  color: #666;
  font-size: 13px;
}

.checkout-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.total-label {
  color: #aaa;
}

.total-price {
  color: #ff5640;
  font-size: 24px;
  font-weight: 700;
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

.confirm-btn.is-disabled {
  background-color: #4a4242;
  color: #888;
  border-color: #4a4242;
}

.purchase-container >>> .el-loading-spinner .path {
  stroke: #ff5640 !important;
}

.purchase-container >>> .el-loading-spinner .el-loading-text {
  color: #ff5640;
}
</style>