<template>
  <div style="background-color: #000000">
    <el-row>
      <el-col :span="4" offset="0">
        <addFilm ref="addFilmRef" :show-add-btn="true" />
      </el-col>

      <!-- 影片卡片 -->
      <el-col
        :span="4"
        v-for="(film, index) in filmList"
        :key="film.id"
        :offset="index > 0 ? 2 : 0"
      >
        <el-card
          @click.native="handleCardClick(film.dbId)"
          style="cursor: pointer"
          shadow="hover"
          :body-style="{ padding: '0px' }"
        >
          <img
            :src="film.coverUrl"
            class="image"
          />
          <div class="filmTitle">
            <span>{{ film.title }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <el-empty v-if="filmList.length === 0" description="暂无影片" />
    <!-- 分页 -->
    <pages :pageProp="pageData" @page-change="handleCurrentChange" />
  </div>
</template>

<script>
import pages from "@/components/pages.vue";
import addFilm from "@/components/addFilm.vue";
import sendRequest from "@/router/request";
export default {
  created() {
    this.getFilmList(0);
  },

  components: {
    pages,
    addFilm,
  },

  data() {
    return {
      filmList: [],
      pageData: {
        pageable: {},
        totalElements: 0,
        totalPages: 0,
      },
    };
  },
  computed: {
    authRole() {
      return this.$authStore.role === "1";
    },
  },
  methods: {
    emptyAddFilm() {
      this.$refs.addFilmRef.showDialog();

    },
    getFilmList(page) {
      sendRequest
        .get("film/getFilmList", {
          params: {
            page: page,
          },
        })
        .then((res) => {
          console.log(res);
          this.filmList = res.data.content;
          this.pageData.pageable = res.data.pageable;
          this.pageData.totalElements = res.data.totalElements;
          this.pageData.totalPages = res.data.totalPages;
          console.log(this.pageData);
        })
        .catch((err) => {
          console.log(err);
        });
    },
    handleCardClick(dbId) {
      console.log("点击了卡片");
      console.log(dbId);
    },
    handleAddFilm() {},

    handleCurrentChange(newPage) {
      // TODO 子组件触发分页事件时，更新当前页码并发送请求
      this.getFilmList(newPage);
    },
  },
};
</script>

<style scoped>
.el-empty {
  background-color: #000000;
}
.addFilmBtn {
  background-color: #ff5640;
  border-color: #ff5640;
}
.addFilmBtn:hover {
  background-color: #ff5640dc;
}
.addFilmBtn:active {
  background-color: #ff5640b1;
}

/* 卡片 */
.bottom {
  margin-top: 13px;
  line-height: 12px;
}

.button {
  padding: 0;
  float: right;
}

.image {
  width: 100%;
  display: block;
}

.clearfix:before,
.clearfix:after {
  display: table;
  content: "";
}

.clearfix:after {
  clear: both;
}
::v-deep .el-card {
  background-color: #000000; /* 背景改为黑色 */
  /* box-shadow: 5px 0 15px 2px #ff5640b1; 外发光阴影 */
  border: 1px solid #ff5640b1; /* 边框同色 */
}

.filmTitle {
  padding: 10px;
  background-color: #000000;
  color: #ffffff;
  transition: background-color 0.3s ease-in-out;
  overflow: hidden;
  z-index: 1;
  position: relative;
}
.filmTitle::before {
  content: "";
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: #ee1405;
  clip-path: circle(0% at 0% 0%);
  background-image: linear-gradient(to right, #ee1405, #760800);
  transition: clip-path 0.6s cubic-bezier(0.25, 0.46, 0.45, 0.94);
  z-index: -1;
}
.filmTitle:hover::before {
  clip-path: circle(100% at 0% 0%);
}
</style>