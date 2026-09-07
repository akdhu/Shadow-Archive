<template>
  <el-empty v-if="filmList.length === 0">
    <el-button class="addFilmBtn" type="primary" size="primary"
      >影片上新</el-button
    >
  </el-empty>
  <div v-else>
    <el-row>
      <el-col
        :span="6"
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
          <div style="padding: 14px">
            <span>{{ film.filmName }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import sendRequest from "@/router/request";
export default {
  created() {
    sendRequest
      .get("film/getFilmList", {
        params: {
          page: this.page,
        },
      })
      .then((res) => {
        console.log(res);
        this.filmList = res.data.content;
        console.log(this.filmList);
      })
      .catch((err) => {
        console.log(err);
      });
  },
  data() {
    return {
      page: 1,
      filmList: [],
    };
  },
  methods: {
    handleCardClick(dbId) {
      console.log("点击了卡片");
      console.log(dbId);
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
</style>