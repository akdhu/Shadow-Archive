<template>
  <div class="seat-picker">
    <!-- 银幕 -->
    <div class="screen">银 幕</div>

    <!-- 座位网格 -->
    <div class="seat-map">
      <!--X轴坐标 -->
      <div class="seat-row header">
        <span class="row-label"></span>
        <div class="row-seats">
          <span v-for="c in maxCols" :key="'col' + c" class="seat-cell col-idx">{{ c }}</span>
        </div>
      </div>

      <!-- Y轴坐标 -->
      <div v-for="row in layout" :key="row.name" class="seat-row">
        <span class="row-label">{{ row.name }}</span>
        <div class="row-seats">
          <template v-for="(seat, i) in row.seats">
            <span v-if="seat" :key="seat.id" class="seat-cell">
              <span
                class="seat"
                :class="seatClass(seat)"
                @click="toggle(seat)"
              ></span>
            </span>
            <span v-else :key="'gap' + i" class="seat-cell gap"></span>
          </template>
        </div>
      </div>
    </div>

    <!-- 图例 -->
    <div class="legend">
      <span class="lg"><i class="dot avail"></i>可选</span>
      <span class="lg"><i class="dot picked"></i>已选</span>
      <span class="lg"><i class="dot sold"></i>已售</span>
    </div>
  </div>
</template>

<script>
export default {
  name: 'SeatPicker',
  props: {
    // 座位布局：数据模型 [{ name:'A', seats:[{id:'A1',status:0}, null, ...] }]
    layout: {
      type: Array,
      default: () => [],
    },
    // 已选座位 id 集合（v-model）
    value: {
      type: Array,
      default: () => [],
    },
    // 最大可选数限制
    max: {
      type: Number,
      default: 6,
    },
  },
  computed: {
    // 计算最大列数
    maxCols() {
      let max = 0;
      this.layout.forEach((row) => {
        if (row.seats.length > max) max = row.seats.length;
      });
      return max;
    },
  },
  methods: {
    seatClass(seat) {
      if (seat.status === 1) return 'sold';
      if (this.value.includes(seat.id)) return 'picked';
      return 'avail';
    },
    toggle(seat) {
      if (seat.status === 1) return;

      // 判断座位是否已经被选中
      const idx = this.value.indexOf(seat.id);
      let next;
      if (idx > -1) {
        // 已被选择，返回数组中除当前座位外的所有座位
        next = this.value.filter((id) => id !== seat.id);
      } else {
        // 未被选择，将当前座位添加到数组中
        if (this.value.length >= this.max) return;
        next = this.value.concat(seat.id);
      }
      this.$emit('input', next);
    },
  },
};
</script>

<style scoped>
.seat-picker {
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  padding: 20px 16px;
  overflow-x: auto;
}

.screen {
  text-align: center;
  color: #ff5640;
  letter-spacing: 12px;
  font-size: 14px;
  padding: 8px 0;
  background: linear-gradient(90deg, #000000, #2a1a1a, #000000);
  border: 1px solid #ff5640;
  border-radius: 4px;
  margin-bottom: 20px;
}

.seat-map {
  display: inline-block;
  min-width: 100%;
}

.seat-row {
  display: grid;
  grid-template-columns: 24px 1fr;
  align-items: center;
  margin-bottom: 8px;
}

.row-label {
  width: 24px;
  text-align: right;
  padding-right: 8px;
  color: #ff6666;
  font-size: 12px;
  line-height: 1;
}

.row-seats {
  display: flex;
  align-items: center;
  justify-content: center;
}

.seat-cell {
  width: 22px;
  height: 22px;
  margin: 2px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.col-idx {
  color: #888888;
  font-size: 11px;
}

.seat {
  width: 20px;
  height: 20px;
  border-radius: 4px;
  cursor: pointer;
  box-sizing: border-box;
  border: 1px solid transparent;
}

.seat.gap {
  border-color: transparent;
}

.seat.avail {
  background-color: #3a3a3a;
  border: 1px solid #5a5a5a;
}
.seat.avail:hover {
  background-color: #55606b;
}

.seat.picked {
  background-color: #ff5640;
  border-color: #ff8a7a;
}

.seat.sold {
  background-color: #1e1d1d;
  border: 1px solid #2c2c2c;
  cursor: not-allowed;
}

.gap {
  background: transparent;
}

.legend {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-top: 18px;
}

.lg {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #aaa;
  font-size: 13px;
}

.dot {
  width: 14px;
  height: 14px;
  border-radius: 3px;
  display: inline-block;
}

.dot.avail {
  background-color: #3a3a3a;
  border: 1px solid #5a5a5a;
}
.dot.picked {
  background-color: #ff5640;
}
.dot.sold {
  background-color: #1e1d1d;
  border: 1px solid #2c2c2c;
}
</style>