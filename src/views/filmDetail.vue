<template>
  <div
    class="out-side-container"
    v-loading="loading"
    element-loading-background="#1e1d1d"
    element-loading-text="加载中..."
  >
    <div class="film-details">
      <el-row :gutter="7">
        <!---------- 一级 -------------->
        <el-col :span="12">
          <div class="film-image">
            <img :src="filmDetail.cover_url" class="image" />
          </div>
        </el-col>

        <el-col :pull="2" :span="6">
          <span class="common-char">影片名:</span>
          <span>{{ filmDetail.title }}</span>
          <!---------- 二级 -------------->
          <el-row>
            <el-col>
              <span class="common-char">原名:</span>
              <span>{{ filmDetail.original_title }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">导演:</span>
              <span>{{ filmDetail.director }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char"> 主演:</span>
              <span v-for="(actor, index) in filmDetail.actors" :key="index">
                {{ actor }}
              </span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">类型:</span>
              <span v-for="type in filmDetail.genres" :key="type">
                {{ type}}
              </span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">国家/地区:</span>
              <span>{{ filmDetail.region }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">语言:</span>
              <span>{{ filmDetail.language }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">上映日期:</span>
              <span>{{ filmDetail.release_year }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <span class="common-char">片长/分钟:</span>
              <span>{{ filmDetail.duration }}</span>
            </el-col>
          </el-row>

          <el-row>
            <el-col>
              <el-button class="button">购票</el-button>
            </el-col>
          </el-row>
          <!---------- 二级 -------------->
        </el-col>

        <el-col :span="6">
          <span v-if="filmDetail.rating === 0" class="common-char">暂无任何评分</span>
          <el-row v-else>
            <el-col>
              <el-rate
                v-model="filmDetail.rating"
                show-score  
                score-template="{value}"
                allow-half
                disabled
                text-color="#ff5640"
              />
              <el-row>
                <el-col>
                  <span class="common-char">评分人数:</span>
                  <span>{{ filmDetail.rate_count }}</span>
                </el-col>
              </el-row>
            </el-col>
          </el-row>
        </el-col>
      </el-row>

      <el-row>
        <div class="card-container">
          <el-col>
            <p style="color: #ff5640dc">剧情简介</p>
            <el-card class="card">
              <p style="color: #ffffff">{{ filmDetail.description }}</p>
            </el-card>
          </el-col>
        </div>
      </el-row>

      <el-row>
        <el-col>
          <p>发布评论</p>
        </el-col>
      </el-row>

      <el-row>
        <el-col>
          <p>评论</p>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";
export default {
  created() {
    this.loadDetail();
  },
  data() {
    return {
      filmDetail: null,
      loading: true,
      rate: 3,
    };
  },
  methods: {
    loadDetail() {
      sendRequest
        .get("/film/details", {
          params: {
            id: this.$route.params.id,
          },
        })
        .then((res) => {
          console.log(res.data);
          this.filmDetail = res.data;
          this.loading = false;
        });
    },
  },
};
</script>

<style scoped>
.common-char{
  margin-right: 5px;
  color:#ff6666;
}
.button {
  background-color: #ff5640;
  color: #ffffff;
  border: 1px solid #000000;
}
.button:hover {
  background-color: #000000;
  color: #ff5640;
  border: 1px solid #ff5640;
}
.button:active {
  background-color: #ff5640dc;
  color: #ffffff;
}
.card-container {
  margin: 0 2vw;
}
.card {
  background-color: #000000;
  border: 1px solid #ff5640dc;
  border-radius: 10px;
}
.out-side-container {
  background-color: #000000;
  min-height: 100vh;
  padding-top: 20vh;
}
.film-details {
  background-color: #1e1d1d;
  color: #ffffff;
  min-height: 100vh;
}
/* 改变 loading 动画颜色 */
.out-side-container >>> .el-loading-spinner .path {
  stroke: #ff5640 !important;
}

/* 改变 loading 文字颜色（如果有） */
.out-side-container >>> .el-loading-spinner .el-loading-text {
  color: #ff5640;
}
.film-image {
  width: 50%;
  height: auto;
  transform: translateY(-25%);
  position: relative;
  z-index: 1;
}
.film-image img {
  width: 100%;
  aspect-ratio: 4 / 5;
  border-radius: 10px;
  display: block;
  object-fit: cover;
}
</style>