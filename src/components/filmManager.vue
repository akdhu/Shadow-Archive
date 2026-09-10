<template>
  <el-empty v-if="filmList.length === 0">
    <el-button class="addFilmBtn" type="primary" size="primary"
      >影片上新</el-button
    >
  </el-empty>
  <div v-else style="background-color: #000000">
    <el-row>
      <!-- 固定的添加影片卡片 -->
      <el-col :span="4" offset="0">
        <el-card
          @click.native="dialogFormVisible = true"
          style="cursor: pointer"
          shadow="hover"
          :body-style="{ padding: '0px' }"
        >
          <div class="addFilmCard">
            <i class="el-icon-plus"></i>
            <p>影片上新</p>
          </div>
        </el-card>

        <el-dialog
          title="影片上新"
          :visible.sync="dialogFormVisible"
          width="600px"
          class="film-dialog"
        >
          <el-form :model="filmForm" label-width="0" class="film-form">
            <el-row :gutter="20">
              <el-col :span="8">
                <el-upload
                  class="cover-uploader"
                  action="#"
                  :show-file-list="false"
                  :on-success="handleCoverSuccess"
                  :before-upload="beforeCoverUpload"
                  :on-change="handleCoverChange"
                >
                  <img
                    v-if="filmForm.coverUrl"
                    :src="filmForm.coverUrl"
                    class="cover"
                  />
                  <i v-else class="el-icon-plus cover-uploader-icon"></i>
                </el-upload>
              </el-col>
              <el-col :span="16">
                <el-form-item>
                  <el-input
                    v-model="filmForm.filmName"
                    placeholder="影片标题"
                    class="film-input"
                  ></el-input>
                </el-form-item>
                <el-form-item label="售票数量">
                 <el-input-number
                    v-model="filmForm.ticketCount"                  
                    :min="0"
                    :step="1"
                    class="film-input ticket-input"
                    controls-position="right"
                  ></el-input-number>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item>
              <el-input
                type="textarea"
                :rows="4"
                v-model="filmForm.description"
                placeholder="影片简介"
                class="film-input"
              ></el-input>
            </el-form-item>
          </el-form>
          <div slot="footer" class="dialog-footer">
            <el-button @click="dialogFormVisible = false">取 消</el-button>
            <el-button type="primary" @click="submitFilm">确 定</el-button>
          </div>
        </el-dialog>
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
            src="https://shadow.elemecdn.com/app/element/hamburger.9cf7b091-55e9-11e9-a976-7f4d0b07eef6.png"
            class="image"
          />
          <div class="filmTitle">
            <span>{{ film.filmName }}</span>
          </div>
        </el-card>
      </el-col>
    </el-row>
    <!-- 分页 -->
    <pages :pageProp="pageData" @page-change="handleCurrentChange"/>
  </div>
</template>

<script>
import pages from "@/components/pages.vue";
import sendRequest from "@/router/request";
export default {
  created() {
    sendRequest
      .get("film/getFilmList", {
        params: {
          page: 0,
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

  components:{
    pages,
  },

  data() {
    return {
      filmList: [],
      pageData: {
        pageable:{},
        totalElements:0,
        totalPages:0,
      },
      dialogFormVisible: false,
      filmForm: {
        coverUrl: "",
        filmName: "",
        ticketCount: 0,
        description: "",
      },
    };
  },
  methods: {
    handleCardClick(dbId) {
      console.log("点击了卡片");
      console.log(dbId);
    },
    handleAddFilm() {},
    handleCoverSuccess(res, file) {
      this.filmForm.coverUrl = URL.createObjectURL(file.raw);
    },
    handleCoverChange(file) {
      // 选择文件后立即生成预览 URL
      this.filmForm.coverUrl = URL.createObjectURL(file.raw);
      console.log(this.filmForm.coverUrl);
    },
    beforeCoverUpload(file) {
      const isImage = file.type.startsWith("image/");
      const isLt2M = file.size / 1024 / 1024 < 2;
      if (!isImage) {
        this.$message.error("只能上传图片文件！");
        return false;
      }
      if (!isLt2M) {
        this.$message.error("图片大小不能超过 2MB！");
        return false;
      }
      return true;
    },
    submitFilm() {
      console.log("提交表单", this.filmForm);
      // TODO: 调用接口上传影片
      this.dialogFormVisible = false;
    },
    handleCurrentChange(newPage){
      // TODO 子组件触发分页事件时，更新当前页码并发送请求
      console.log('父组件')
      console.log(newPage);
    }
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
  box-shadow: 5px 0 15px 2px #ff5640b1; /* 外发光阴影 */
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

.addFilmCard {
  aspect-ratio: 4 / 5;
  width: 100%;
  aspect-ratio: 4 / 5;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background-color: #000000;
  background-color: #1a1a1a;
  color: #ff5640;
  font-size: 18px;
  transition: background-color 0.3s;
}
.addFilmCard:hover {
  background-color: #2a2a2a;
}
.addFilmCard i {
  font-size: 48px;
  font-size: clamp(24px, 4vw, 48px);
  margin-bottom: 10px;
}
.addFilmCard p {
  margin: 0;
}
/* 弹窗表单 */
::v-deep .film-dialog .el-dialog {
  background-color: #1a1a1a;
  border: 1px solid #ff5640b1;
  border-radius: 8px;
}
::v-deep .film-dialog .el-dialog__title {
  color: #ffffff;
}
::v-deep .film-dialog .el-dialog__headerbtn .el-dialog__close {
  color: #ffffff;
}
::v-deep .film-dialog .el-dialog__body {
  padding: 20px;
}
.film-form .film-input {
  width: 100%;
}
::v-deep .film-form .el-input__inner {
  background-color: #000000;
  border: 1px solid #ff5640b1;
  color: #ffffff;
}
::v-deep .film-form .el-input__inner::placeholder {
  color: #888888;
}
::v-deep .film-form .el-textarea__inner {
  background-color: #000000;
  border: 1px solid #ff5640b1;
  color: #ffffff;
}
::v-deep .film-form .el-textarea__inner::placeholder {
  color: #888888;
}
::v-deep .film-form .el-select .el-input__inner {
  background-color: #000000;
}
::v-deep .film-form .el-select-dropdown {
  background-color: #1a1a1a;
  border: 1px solid #ff5640b1;
}
::v-deep .film-form .el-select-dropdown__item {
  color: #ffffff;
}
::v-deep .film-form .el-select-dropdown__item.hover {
  background-color: #ff564033;
}
::v-deep .film-form .el-select-dropdown__item.selected {
  color: #ff5640;
}
/* 数字输入框调整按钮样式 */
::v-deep .film-form .el-input-number .el-input-number__increase,
::v-deep .film-form .el-input-number .el-input-number__decrease {
  background-color: #000000;
  border-color: #ff5640b1;
  color: #ff5640;
}
::v-deep .film-form .el-input-number .el-input-number__increase:hover,
::v-deep .film-form .el-input-number .el-input-number__decrease:hover {
  background-color: #ff5640;
  color: #ffffff;
}
::v-deep .film-form .el-input-number .el-input-number__increase i,
::v-deep .film-form .el-input-number .el-input-number__decrease i {
  color: #ff5640;
}
::v-deep .film-form .el-input-number .el-input-number__increase:hover i,
::v-deep .film-form .el-input-number .el-input-number__decrease:hover i {
  color: #ffffff;
}

/* 缩略图上传 */
.cover-uploader {
  border: 1px dashed #ff5640b1;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  width: 100%;
  aspect-ratio: 4 / 5;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: #000000;
  transition: border-color 0.3s;
}
.cover-uploader:hover {
  border-color: #ff5640;
}
.cover-uploader-icon {
  font-size: 28px;
  color: #ff5640;
}
.cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

::v-deep .dialog-footer .el-button {
  background-color: #000000;
  border-color: #ff5640b1;
  color: #ffffff;
}
::v-deep .dialog-footer .el-button--primary {
  background-color: #ff5640;
  border-color: #ff5640;
  color: #ffffff;
}
::v-deep .dialog-footer .el-button--primary:hover {
  background-color: #ff5640dc;
}
</style>