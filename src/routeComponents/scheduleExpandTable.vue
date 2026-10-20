<template>
  <div class="expand-body">
    <div class="expand-title">《{{ film.title }}》 排场列表</div>

    <!-- 有排场时展示排场表格 -->
    <template v-if="schedules.length > 0">
      <table class="sched-table">
        <thead>
          <tr>
            <th>日期</th>
            <th>场次</th>
            <th>影厅</th>
            <th>票价</th>
            <th>余座</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="s in schedules" :key="s.id">
            <td class="sched-date">{{ s.date }}</td>
            <td>
              <span class="sched-time">{{ s.time }}</span>
            </td>
            <td class="sched-hall">{{ s.hall }}</td>
            <td>
              <span class="sched-price">￥{{ s.price }}</span>
            </td>
            <td class="sched-left">{{ availableCount(s.seatMap) }} 座</td>
            <td>
              <el-button
                class="del-btn"
                size="mini"
                @click="$emit('delete', film, s)"
                >删除</el-button
              >
            </td>
          </tr>
        </tbody>
      </table>
    </template>

    <!-- 无排场时的空状态 -->
    <el-empty
      v-else
      description="该影片暂无排场，点击右侧「新增」开始排片"
      :image-size="60"
    />
  </div>
</template>

<script>
export default {
  name: "ScheduleExpandTable",
  props: {
    film: {
      type: Object,
      default: () => ({}),
    },
    schedules: {
      type: Array,
      default: () => [],
    },
  },
  methods: {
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
  },
};
</script>

<style scoped>
.expand-body {
  padding: 8px 20px 16px 54px;
  background-color: transparent;
}
.expand-title {
  color: #ff6666;
  font-size: 14px;
  margin-bottom: 12px;
}
.sched-table {
  width: 100%;
  border-collapse: collapse;
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  overflow: hidden;
}
.sched-table th,
.sched-table td {
  padding: 10px 16px;
  text-align: left;
  border-bottom: 1px solid #2c2a2a;
  background-color: #000000;
}
.sched-table th {
  color: #888;
  font-weight: normal;
  font-size: 13px;
  background-color: #171616;
}
.sched-table tbody tr:hover td {
  background-color: #161515;
}
.sched-table tr:last-child td {
  border-bottom: none;
}
.sched-date {
  color: #aaa;
  font-size: 13px;
}
.sched-time {
  font-size: 15px;
  font-weight: 600;
}
.sched-hall {
  color: #aaa;
}
.sched-price {
  color: #ff5640;
  font-weight: 600;
}
.sched-left {
  color: #888;
  font-size: 13px;
}
.del-btn {
  background-color: #2c1210;
  color: #ff5640;
  border-color: #ff5640;
}
.del-btn:hover {
  background-color: #ff5640;
  color: #ffffff;
  border-color: #ff5640;
}
</style>