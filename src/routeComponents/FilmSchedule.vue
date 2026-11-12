<template>
  <div class="schedule-container">
    <div class="schedule-card">
      <!-- 顶部标题 + 搜索 -->
      <div class="schedule-header">
        <div class="header-left">
          <h2 class="page-title">排片管理</h2>
          <span class="header-tip">
            点击「查看」展开已有排场，点击「新增」为该影片排片
          </span>
        </div>
        <div class="search-box">
          <el-input
            v-model="searchKeyword"
            placeholder="输入片名搜索"
            clearable
            class="search-input"
            @keyup.enter.native="loadFilms(1)"
            @clear="loadFilms(1)"
          >
            <i
              slot="prefix"
              class="el-icon-search search-icon"
              @click="loadFilms(1)"
            ></i>
          </el-input>
        </div>
      </div>

      <!-- 影片表格 -->
      <el-table
        :data="movieList"
        row-key="id"
        :expand-row-keys="expandedRows"
        class="film-table"
        @expand-change="handleExpandChange"
      >
        <!-- 展开行：已排场次 -->
        <el-table-column type="expand">
          <template slot-scope="props">
            <schedule-expand-table
              :movie="props.row"
              :schedules="scheduleMap[props.row.id] || []"
              @delete="removeSchedule"
            ></schedule-expand-table>
          </template>
        </el-table-column>

        <el-table-column label="封面" width="90">
          <template slot-scope="props">
            <img :src="props.row.cover_url" class="film-cover" />
          </template>
        </el-table-column>

        <el-table-column label="片名" min-width="180">
          <template slot-scope="props">
            <span class="film-title">{{ props.row.title }}</span>
          </template>
        </el-table-column>

        <el-table-column label="地区 / 年份" width="160">
          <template slot-scope="props">
            <span class="film-sub"
              >{{ props.row.region }} · {{ props.row.release_year }}</span
            >
          </template>
        </el-table-column>

        <el-table-column label="时长" width="100">
          <template slot-scope="props">
            <span class="film-sub">{{ props.row.duration }} 分钟</span>
          </template>
        </el-table-column>

        <el-table-column label="类型" min-width="160">
          <template slot-scope="props">
            <el-tag
              v-for="genre in props.row.genres"
              :key="genre"
              class="genre-tag"
              >{{ genre }}</el-tag
            >
          </template>
        </el-table-column>

        <el-table-column label="操作" width="170" align="center">
          <template slot-scope="props">
            <el-button
              class="view-btn"
              size="mini"
              @click="toggleExpand(props.row)"
              >{{ isExpanded(props.row.id) ? "收起" : "查看" }}</el-button
            >
            <el-button
              class="add-btn"
              size="mini"
              @click="openDialog(props.row)"
              >新增</el-button
            >
          </template>
        </el-table-column>
      </el-table>
      <el-empty
        v-if="movieList.length === 0"
        description="暂无影片"
        :image-size="80"
        class="empty-list"
      />
      <div class="load-status" v-show="movieList.length > 0">
        <span v-if="loadingMore">加载中…</span>
        <span v-else-if="hasMore">↓ 上拉加载更多</span>
        <span v-else>— 没有更多了 —</span>
      </div>
    </div>

    <!-- 新增排片弹窗 -->
    <schedule-add-dialog
      :visible.sync="dialogVisible"
      :movie="currentMovie"
      :submitting="submitting"
      @confirm="submitSchedule"
    ></schedule-add-dialog>
  </div>
</template>

<script>
import sendRequest from "@/router/request";
import scheduleExpandTable from "@/routeComponents/scheduleExpandTable.vue";
import scheduleAddDialog from "@/routeComponents/scheduleAddDialog.vue";

export default {
  name: "FilmSchedule",
  components: { scheduleExpandTable, scheduleAddDialog },
  data() {
    return {
      movieList: [],
      scheduleMap: {},
      expandedRows: [],
      searchKeyword: "",
      currentMovie: null,
      dialogVisible: false,
      submitting: false,
      // 分页 / 加载更多相关
      currentPage: 1,
      pageSize: 10,
      totalPages: 1,
      loadingMore: false,
      hasMore: true,
    };
  },
  computed: {},
  created() {
    window.addEventListener("scroll", this.onScroll);
    this.loadMovies(1);
  },
  // 页面销毁时移除滚动监听，避免内存泄漏
  destroyed() {
    window.removeEventListener("scroll", this.onScroll);
  },
  methods: {
    /**
     * 滚动到页面底部时触发下一页加载
     */
    onScroll() {
      if (this.loadingMore || !this.hasMore) return;
      const scrollHeight = document.documentElement.scrollHeight;
      const scrollTop =
        document.documentElement.scrollTop || document.body.scrollTop;
      const clientHeight = document.documentElement.clientHeight;
      // 距离底部不足 80px 时触发加载下一页
      if (scrollTop + clientHeight >= scrollHeight - 20) {
        this.loadMovies(this.currentPage + 1, true);
      }
    },
    /**
     * 从后端拉取影片列表
     *
     * 后端数据模型（film/getFilmList 或 film/searchFilms，均可分页）：
     * {
     *   content: [                      // 当前页影片数组
     *     {
     *       id: number,                // 影片 id
     *       title: string,             // 片名
     *       cover_url: string,         // 封面地址
     *       region: string,            // 地区
     *       release_year: number,      // 发行年份
     *       duration: number,          // 时长（分钟）
     *       genres: string[]           // 类型列表
     *     }
     *   ],
     *   totalElements: number,         // 总条数
     *   totalPages: number             // 总页数
     * }
     */
    loadMovies(page, append = false) {
      const keyword = this.searchKeyword.trim();
      // 搜索时走 film/searchFilms 接口，否则走 film/getFilmList 接口
      const url = keyword
        ? "film/scheduled/searchFilms"
        : "film/schedule/getFilmList";
      const params = keyword ? { page, q: keyword } : { page };
      if (page > 1) this.loadingMore = true;
      sendRequest
        .get(url, { params })
        .then((res) => {
          const content = res.data.content || [];
          // 判断是否是分页加载的请求，拼接或者直接赋值
          this.movieList = append ? this.movieList.concat(content) : content;

          this.totalPages =
            res.data.totalPages != null ? res.data.totalPages : 1;
          this.currentPage = page;
          this.hasMore = page < this.totalPages;
        })
        .catch(() => {})
        .finally(() => {
          this.loadingMore = false;
        });
    },
    /**
     * 从后端拉取某部影片的所有排场
     *
     * 后端数据模型（按 filmId 拉取该影片所有排场）：
     * {
     *   id: number,              // 排场 id
     *   movieId: number,          // 影片 id
     *   date: string,            // 放映日期 yyyy-MM-dd
     *   time: string,            // 放映时间 HH:mm
     *   hall: string,            // 影厅名称
     *   price: number,           // 票价（元）
     *   remaining: number        // 余座
     * }
     * 座位图（seatMap）不作为排场的一部分下发，仅供购票页按场次单独请求渲染。
     */
    loadSchedules(movieId) {
      if (this.scheduleMap[movieId]) return;
      sendRequest
        .get("film/schedule/getScheduleds", {
          params: { movieId: movieId },
        })
        .then((res) => {
          // res.data 为当前影片的排场数组
          this.$set(this.scheduleMap, movieId, res.data || []);
        })
        .catch(() => {});
    },
    // 点击「查看」/「收起」切换展开
    toggleExpand(row) {
      if (this.isExpanded(row.id)) {
        this.expandedRows = this.expandedRows.filter((id) => id !== row.id);
      } else {
        this.expandedRows = [row.id];
        this.loadSchedules(row.id);
      }
    },
    // 兼容 el-table 自带的展开箭头行为
    handleExpandChange(row) {
      if (this.isExpanded(row.id)) {
        this.expandedRows = this.expandedRows.filter((id) => id !== row.id);
      } else {
        this.expandedRows = [row.id];
        this.loadSchedules(row.id);
      }
    },
    isExpanded(id) {
      return this.expandedRows.includes(id);
    },
    openDialog(row) {
      this.currentMovie = row;
      this.dialogVisible = true;
    },
    removeSchedule(movie, s) {
      this.$confirm(
        `确定删除该场次（${s.date} ${s.time} · ${s.hall}）吗？`,
        "提示",
        {
          confirmButtonText: "确定",
          cancelButtonText: "取消",
          type: "warning",
        }
      )
        .then(() => {
          //  调用后端删除接口
          sendRequest
            .delete("film/schedule/delete", { params: { scheduleID: s.id } })
            .then(() => {
              this.$message.success("删除成功");
            })
            .catch(() => {
              this.$message.error("删除失败");
            });
          const list = this.scheduleMap[movie.id] || [];
          this.$set(
            this.scheduleMap,
            movie.id,
            list.filter((item) => item.id !== s.id)
          );
          this.$message.success("删除成功");
        })
        .catch(() => {});
    },
    //  提交排片
    submitSchedule(data) {
      console.log("新增排场");
      this.submitting = true;
      sendRequest
        .post("film/schedule/addSchedule", data)
        .then((res) => {
          const resp = res.data || {};
          // 以后端返回为准，缺失时回退到提交参数
          const movieId = resp.movieId != null ? resp.movieId : data.movieId;
          const list = this.scheduleMap[movieId] || [];
          list.push({
            id: resp.id,
            filmId: resp.filmId != null ? resp.filmId : movieId,
            date: resp.date != null ? resp.date : data.date,
            time: resp.time != null ? resp.time : data.time,
            hall: resp.hall != null ? resp.hall : data.hall,
            price: resp.price != null ? resp.price : data.price,
            remaining: resp.remaining != null ? resp.remaining : 0,
          });
          this.$set(this.scheduleMap, movieId, list);
          this.$message.success("排片成功");
          this.dialogVisible = false;
        })
        .catch(() => {
          this.$message.error("排片失败");
        })
        .finally(() => {
          this.submitting = false;
        });
    },
  },
};
</script>

<style scoped>
.schedule-container {
  min-height: 100vh;
  background-color: #000000;
  display: flex;
  justify-content: center;
  padding: 40px 16px;
}

.schedule-card {
  width: 960px;
  max-width: 100%;
  background-color: #1e1d1d;
  border: 1px solid #ff5640dc;
  border-radius: 12px;
  padding: 28px 32px;
  color: #ffffff;
  align-self: flex-start;
}

.schedule-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #4a4242;
  padding-bottom: 16px;
  margin-bottom: 20px;
  flex-wrap: wrap;
  gap: 12px;
}

.header-left {
  display: flex;
  align-items: baseline;
  gap: 12px;
  flex-wrap: wrap;
}

.page-title {
  font-size: 22px;
  font-weight: 700;
  color: #ff5640;
  margin: 0;
}

.header-tip {
  color: #888;
  font-size: 13px;
}

.search-box {
  width: 240px;
}
.search-input ::v-deep .el-input__inner {
  background-color: #000000;
  border-color: #4a4242;
  color: #ffffff;
}
.search-input ::v-deep .el-input__inner:focus {
  border-color: #ff5640;
}
.search-input ::v-deep .el-input__prefix {
  display: flex;
  align-items: center;
  line-height: 1;
}
.search-icon {
  color: #ff5640;
  cursor: pointer;
  font-size: 15px;
}

/* 影片表格 */
.film-table {
  background-color: #000000;
}
.film-table ::v-deep .el-table__header th {
  background-color: #171616;
  color: #888;
  border-bottom: 1px solid #2c2a2a;
}
.film-table ::v-deep .el-table__body td {
  border-bottom: 1px solid #2c2a2a;
}
.film-table ::v-deep .el-table__row {
  background-color: #000000;
}
/* 修复：覆盖 Element 默认的白色悬停背景，保持主题 */
.film-table ::v-deep .el-table__row:hover > td,
.film-table ::v-deep .el-table--enable-row-hover .el-table__body tr:hover > td,
.film-table ::v-deep .el-table__body tr:hover > td.el-table__cell {
  background-color: #2a1a1a !important;
}
.film-table ::v-deep .el-table__expanded-cell {
  background-color: #0d0c0c !important;
}
.film-table ::v-deep .el-table__expanded-cell:hover {
  background-color: #0d0c0c !important;
}
.film-table ::v-deep .el-table__expand-icon {
  color: #ff5640;
}
.film-table ::v-deep .el-table__body,
.film-table ::v-deep .el-table__header {
  background-color: transparent;
}

.film-cover {
  width: 48px;
  height: 64px;
  object-fit: cover;
  border-radius: 4px;
  border: 1px solid #ff5640b1;
  display: block;
}

.film-title {
  font-size: 15px;
  font-weight: 600;
  color: #ffffff;
}
.film-sub {
  color: #aaa;
  font-size: 13px;
}
.genre-tag {
  margin-right: 4px;
  background-color: #000000;
  border-color: #ff5640;
  color: #ffffff;
  font-size: 12px;
  height: 22px;
  line-height: 20px;
}

.view-btn {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}
.view-btn:hover {
  background-color: #ff5640;
  color: #ffffff;
  border-color: #ff5640;
}

.add-btn {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
}
.add-btn:hover {
  background-color: #000000;
  color: #ff5640;
  border-color: #ff5640;
}

.empty-list {
  background-color: transparent;
}
.load-status {
  text-align: center;
  color: #888;
  font-size: 13px;
  padding: 16px 0 4px;
}
</style>