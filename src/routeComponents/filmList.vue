<template>
  <div style="background-color: #000000">
    <div class="film-grid">
      <div class="film-grid-item" v-if="showAddFilm">
        <addFilm ref="addFilmRef" :show-add-btn="showAddFilm" />
      </div>

      <!-- 影片卡片 -->
      <div class="film-grid-item" v-for="film in filmList" :key="film.id">
        <el-card
          @click.native="handleCardClick(film.dbId)"
          style="cursor: pointer"
          shadow="hover"
          :body-style="{ padding: '0px' }"
        >
          <img :src="film.cover_url" class="image" />
          <div class="filmTitle">
            <span>{{ film.title }}</span>
          </div>
        </el-card>
      </div>
    </div>
    <el-empty v-if="filmList.length === 0" description="暂无影片" />
    <!-- 分页 -->
    <pages :pageProp="pageData" @page-change="handleCurrentChange" />
  </div>
</template>

<script>
import pages from "@/components/pages.vue";
import addFilm from "@/routeComponents/addFilm.vue";
import sendRequest from "@/router/request";
export default {
  created() {
    this.loadFilms(1);
  },

  components: {
    pages,
    addFilm,
  },

  props: {
    showAddFilm: {
      type: Boolean,
      default: false,
    },
  },
  watch: {
    "$route.query.q": {
      immediate: true,
      handler(newVal, oldVal) {
        if (newVal !== oldVal) {
          this.loadFilms(1);
        }
      },
    },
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
    loadFilms(page) {
      const keyWord = this.$route.query.q;
      keyWord ? this.searchFilms(page, keyWord) : this.getFilmList(page);
    },
    getFilmList(page) {
      sendRequest
        .get("film/getFilmList", {
          params: {
            page: page,
          },
        })
        .then((res) => {
          this.pageable(res.data);
        })
        .catch((err) => {
          console.log(err);
        });
    },
    searchFilms(page, keyWord) {
      console.log(keyWord);
      sendRequest
        .get("/film/searchFilms", {
          params: {
            page: page,
            q: keyWord,
          },
        })
        .then((res) => {
          this.pageable(res.data);
        })
        .catch(() => {});
    },
    pageable(data) {
      this.filmList = data.content;
      console.log(this.filmList);
      this.pageData.pageable = data.pageable;
      this.pageData.totalElements = data.totalElements;
      this.pageData.totalPages = data.totalPages;
      console.log(this.pageData);
    },
    handleCardClick(dbId) {
      console.log("点击了卡片");
      console.log(dbId);
    },
    handleAddFilm() {},

    handleCurrentChange(newPage) {
      console.log("分页改变了");
      console.log(this.$route.query.q);
      // TODO 子组件触发分页事件时，更新当前页码并发送请求
      this.loadFilms(newPage);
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
  height: auto;
  aspect-ratio: 4 / 5;
  display: block;
  object-fit: cover;
}

.clearfix:before,
.clearfix:after {
  display: table;
  content: "";
}

.clearfix:after {
  clear: both;
}
.film-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.film-grid-item {
  flex: 0 0 calc((100% - 16px * 5) / 6);
  min-width: 0;
}

::v-deep .el-card {
  background-color: #000000;
  border: 1px solid #ff5640b1;
}
::v-deep .el-card:hover {
  box-shadow: 5px 0 15px 2px #ff5640b1;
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