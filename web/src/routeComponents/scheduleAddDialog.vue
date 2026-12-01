<template>
  <el-dialog
    :visible.sync="dialogVisible"
    title="新增排片"
    width="460px"
    class="schedule-dialog"
    @closed="closed"
  >
    <div v-if="movie" class="dialog-movie">
      <img :src="movie.cover_url" class="dialog-cover" />
      <div>
        <div class="dialog-movie-title">{{ movie.title }}</div>
        <div class="dialog-movie-meta">
          {{ movie.duration }} 分钟 · {{ movie.release_year }}
        </div>
      </div>
    </div>

    <el-form label-width="70px" class="schedule-form">
      <el-form-item label="放映日期">
        <el-date-picker
          v-model="form.date"
          type="date"
          placeholder="选择放映日期"
          value-format="yyyy-MM-dd"
          class="form-control"
          :picker-options="datePickerOptions"
        ></el-date-picker>
      </el-form-item>

      <el-form-item label="放映时间">
        <el-time-picker
          v-model="form.time"
          placeholder="选择开始时间"
          format="HH:mm"
          value-format="HH:mm"
          class="form-control"
        ></el-time-picker>
      </el-form-item>

      <el-form-item label="开售时间">
        <el-date-picker
          v-model="form.saleStartTime"
          type="datetime"
          placeholder="选择排片开售时间"
          value-format="yyyy-MM-dd HH:mm:ss"
          class="form-control"
        ></el-date-picker>
      </el-form-item>

      <el-form-item label="停售时间">
        <el-date-picker
          v-model="form.saleEndTime"
          type="datetime"
          placeholder="选择排片停售时间"
          value-format="yyyy-MM-dd HH:mm:ss"
          class="form-control"
        ></el-date-picker>
      </el-form-item>

      <el-form-item label="放映影厅">
        <el-select
          v-model="form.hall"
          placeholder="请选择影厅"
          class="form-control"
        >
          <el-option
            v-for="h in hallOptions"
            :key="h"
            :label="h"
            :value="h"
          ></el-option>
        </el-select>
      </el-form-item>

      <el-form-item label="票价（元）">
        <el-input
          v-model="form.price"
          placeholder="请输入票价"
          class="form-control price-input"
        ></el-input>
      </el-form-item>
    </el-form>

    <div slot="footer" class="dialog-footer">
      <el-button class="dialog-cancel-btn" @click="dialogVisible = false"
        >取 消</el-button
      >
      <el-button
        type="primary"
        class="confirm-btn"
        :loading="submitting"
        @click="handleConfirm"
        >确 定</el-button
      >
    </div>
  </el-dialog>
</template>

<script>
// 可选的影厅列表
const HALLS = ["巨幕厅", "杜比厅", "4DX厅", "IMAX厅"];

export default {
  name: "ScheduleAddDialog",
  props: {
    visible: {
      type: Boolean,
      default: false,
    },
    movie: {
      type: Object,
      default: () => null,
    },
    submitting: {
      type: Boolean,
      default: false,
    },
  },
  data() {
    return {
      hallOptions: HALLS,
      form: {
        date: "",
        time: "",
        saleStartTime: "",
        saleEndTime: "",
        hall: "",
        price: 35,
      },
      datePickerOptions: {
        disabledDate(time) {
          return time.getTime() < Date.now() - 8.64e7;
        },
      },
    };
  },
  computed: {
    dialogVisible: {
      get() {
        return this.visible;
      },
      set(val) {
        this.$emit("update:visible", val);
      },
    },
  },
  watch: {
    visible(val) {
      if (val) this.resetForm();
    },
  },
  methods: {
    resetForm() {
      this.form = {
        date: "",
        time: "",
        saleStartTime: "",
        saleEndTime: "",
        hall: "",
        price: 35,
      };
    },
    closed() {
      this.$emit("update:visible", false);
    },
    handleConfirm() {
      const { date, time, hall, saleStartTime, saleEndTime } = this.form;
      if (!date) return this.$message.warning("请选择放映日期");
      if (!time) return this.$message.warning("请选择放映时间");
      if (!saleStartTime) return this.$message.warning("请选择排片开售时间");
      if (!saleEndTime) return this.$message.warning("请选择排片停售时间");
      if (!hall) return this.$message.warning("请选择放映影厅");
      const price = Number(this.form.price);
      if (isNaN(price) || price < 0) {
        return this.$message.warning("请输入正确的票价");
      }
      // 根据开售/停售时间计算排片状态：1=待售，2=开售，3=停售
      const now = Date.now();
      const start = new Date(saleStartTime).getTime();
      const end = new Date(saleEndTime).getTime();
      let status;
      if (now < start) {
        status = 1;
      } else if (now >= start && now <= end) {
        status = 2;
      } else {
        status = 3;
      }
      // 向父组件提交排场数据
      console.log("电影id",this.movie.id)
      this.$emit("confirm", {
        movieId: this.movie.id,
        date,
        time,
        hall,
        price,
        saleStartTime,
        saleEndTime,
        status,
      });
    },
  },
};
</script>

<style>
/* 说明：el-dialog 默认挂载到 body（teleport），scoped 样式不会作用到弹窗，
   因此这里使用全局样式，并以 .schedule-dialog 类作前缀隔离。 */
.schedule-dialog .el-dialog {
  background-color: #1e1d1d;
  border: 1px solid #ff5640dc;
  border-radius: 10px;
}
.schedule-dialog .el-dialog__title {
  color: #ff5640;
}
.schedule-dialog .el-dialog__headerbtn .el-dialog__close {
  color: #aaa;
}
.schedule-dialog .el-form-item__label {
  color: #aaa;
}

.schedule-dialog .dialog-movie {
  display: flex;
  gap: 14px;
  padding: 12px;
  background-color: #000000;
  border: 1px solid #4a4242;
  border-radius: 8px;
  margin-bottom: 18px;
}
.schedule-dialog .dialog-cover {
  width: 56px;
  height: 76px;
  object-fit: cover;
  border-radius: 5px;
  border: 1px solid #ff5640b1;
}
.schedule-dialog .dialog-movie-title {
  font-size: 16px;
  font-weight: 600;
}
.schedule-dialog .dialog-movie-meta {
  color: #888;
  font-size: 12px;
  margin-top: 6px;
}

.schedule-dialog .form-control {
  width: 100%;
}
.schedule-dialog .price-input .el-input__inner {
  text-align: left;
}

/* 深色控件：覆盖日期、时间、票价、影厅等所有 el-input 的默认白色背景 */
.schedule-dialog .el-input__inner {
  background-color: #000000;
  border-color: #4a4242;
  color: #ffffff;
}
.schedule-dialog .el-input__inner:focus {
  border-color: #ff5640;
}
.schedule-dialog .el-input__prefix,
.schedule-dialog .el-input__suffix {
  color: #888;
}

/* 确定按钮 */
.schedule-dialog .confirm-btn {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
}
.schedule-dialog .confirm-btn:hover,
.schedule-dialog .confirm-btn:focus {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}

/* 取消按钮：与列表的「查看」按钮样式一致 */
.schedule-dialog .dialog-cancel-btn {
  background-color: #000000;
  color: #ff5640;
  border: 1px solid #ff5640;
}
.schedule-dialog .dialog-cancel-btn:hover,
.schedule-dialog .dialog-cancel-btn:focus {
  background-color: #ff5640;
  color: #ffffff;
  border-color: #ff5640;
}
</style>

<style>
/* 影厅下拉选项面板被挂载到 body，单独做全局深色处理 */
.el-select-dropdown {
  background-color: #000000;
  border: 1px solid #ff5640b1;
}
.el-select-dropdown .el-select-dropdown__item {
  color: #ffffff;
}
.el-select-dropdown .el-select-dropdown__item.hover,
.el-select-dropdown .el-select-dropdown__item:hover {
  background-color: #2a1a1a;
  color: #ff5640;
}
.el-select-dropdown .popper__arrow::after {
  border-bottom-color: #000000 !important;
}
</style>