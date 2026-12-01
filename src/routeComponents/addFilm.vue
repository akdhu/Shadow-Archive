<template>
  <div>
    <!-- 固定的添加影片卡片 -->
    <el-card
      v-if="showAddBtn"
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
      width="700px"
      class="film-dialog"
      @closed="resetForm"
    >
      <el-form :model="filmForm" label-width="0" class="film-form">
      
        <el-row :gutter="20">
          <el-col :span="7">
            <div class="cover-wrapper">
              <p class="field-label">封面</p>
              <el-upload
                class="cover-uploader"
                action="#"
                :show-file-list="false"
                :before-upload="beforeCoverUpload"
                :on-change="handleCoverChange"
                :limit="1"
              >
                <img
                  v-if="filmForm.coverUrl"
                  :src="filmForm.coverUrl"
                  class="cover"
                />
                <i v-else class="el-icon-plus cover-uploader-icon"></i>
              </el-upload>
            </div>
          </el-col>
          <el-col :span="17">
            <div class="fields-group">
              <p class="field-label">影片标题</p>
              <el-input
                v-model="filmForm.title"
                placeholder="请输入影片标题"
                class="film-input"
              ></el-input>
              <p class="field-label" style="margin-top: 14px">原名</p>
              <el-input
                v-model="filmForm.originalTitle"
                placeholder="请输入原名"
                class="film-input"
              ></el-input>
              <el-row :gutter="10" style="margin-top: 14px">
                <el-col :span="12">
                  <p class="field-label">导演</p>
                  <el-input
                    v-model="filmForm.director"
                    placeholder="请输入导演"
                    class="film-input"
                  ></el-input>
                </el-col>
                <el-col :span="12">
                  <p class="field-label">语言</p>
                  <el-input
                    v-model="filmForm.language"
                    placeholder="如：英语、日语"
                    class="film-input"
                  ></el-input>
                </el-col>
              </el-row>
              <el-row :gutter="10" style="margin-top: 14px">
                <el-col :span="12">
                  <p class="field-label">地区</p>
                  <el-input
                    v-model="filmForm.region"
                    placeholder="如：美国、日本"
                    class="film-input"
                  ></el-input>
                </el-col>
                <el-col :span="6">
                  <p class="field-label">发行年份</p>
                  <el-input-number
                    v-model="filmForm.releaseYear"
                    :min="1888"
                    :max="2099"
                    :step="1"
                    class="film-input num-input"
                    controls-position="right"
                  ></el-input-number>
                </el-col>
                <el-col :span="6">
                  <p class="field-label">时长（分钟）</p>
                  <el-input-number
                    v-model="filmForm.duration"
                    :min="1"
                    :max="999"
                    :step="1"
                    class="film-input num-input"
                    controls-position="right"
                  ></el-input-number>
                </el-col>
              </el-row>
            </div>
          </el-col>
        </el-row>


        <el-row :gutter="20" style="margin-top: 20px">
          <el-col :span="12">
            <p class="field-label">演员</p>
            <el-select
              v-model="filmForm.actors"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="输入演员姓名后回车添加"
              class="film-input tag-select"
            >
              <el-option
                v-for="item in filmForm.actors"
                :key="item"
                :label="item"
                :value="item"
              ></el-option>
            </el-select>
          </el-col>
          <el-col :span="12">
            <p class="field-label">类型</p>
            <el-select
              v-model="filmForm.genres"
              multiple
              filterable
              allow-create
              default-first-option
              placeholder="输入类型后回车添加"
              class="film-input tag-select"
            >
              <el-option
                v-for="item in genreOptions"
                :key="item"
                :label="item"
                :value="item"
              ></el-option>
            </el-select>
          </el-col>
        </el-row>


        <!-- 售票数量 -->
        <el-row :gutter="20" style="margin-top: 20px">
          <el-col :span="8">
            <p class="field-label">售票数量</p>
            <el-input-number
              v-model="filmForm.ticketCount"
              :min="0"
              :step="1"
              class="film-input num-input"
              controls-position="right"
            ></el-input-number>
            <!-- <div class="field-hint">0 表示不限量</div> -->
          </el-col>
        </el-row>

        <div class="desc-section">
          <p class="field-label">影片简介</p>
          <el-input
            type="textarea"
            :rows="3"
            v-model="filmForm.description"
            placeholder="请输入影片简介"
            class="film-input"
          ></el-input>
        </div>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button @click="dialogFormVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitFilm">确 定</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import sendRequest from '@/router/request';

// 预置常用电影类型
const DEFAULT_GENRES = ['剧情', '喜剧', '动作', '科幻', '悬疑', '恐怖', '爱情', '纪录片', '动画', '犯罪', '奇幻', '冒险', '战争', '历史', '音乐'];
export default {
  props: {
    showAddBtn: {
      type: Boolean,
      default: false,
    },
    genreOptions: {
      type: Array,
      default: () => [...DEFAULT_GENRES]
    }
  },
  data() {
    return {
      dialogFormVisible: false,
      submitting: false,
      genreOptions: ['剧情', '喜剧', '动作', '科幻', '悬疑', '恐怖', '爱情', '纪录片', '动画', '犯罪', '奇幻', '冒险', '战争', '历史', '音乐'],
      filmForm: {
        coverUrl: "",
        coverFile: null,
        title: "",
        originalTitle: "",
        director: "",
        language: "",
        region: "",
        releaseYear: new Date().getFullYear(),
        duration: 90,
        actors: [],
        genres: [],
        description: "",
      },
    };
  },
  methods: {
    showForm() {
      this.dialogFormVisible = true;
    },
    handleCoverChange(file) {
      // 选择文件后立即生成预览 URL
      this.filmForm.coverUrl = URL.createObjectURL(file.raw);
      this.filmForm.coverFile = file.raw || file;
      console.log(this.filmForm.coverFile);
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
    resetForm() {
      if (this.filmForm.coverUrl) {
        URL.revokeObjectURL(this.filmForm.coverUrl);
      }
      this.filmForm = {
        coverUrl: "",
        coverFile: null,
        title: "",
        originalTitle: "",
        director: "",
        language: "",
        region: "",
        releaseYear: new Date().getFullYear(),
        duration: 90,
        ticketCount: 0,
        actors: [],
        genres: [],
        description: "",
      };
    },
    validateForm() {
      if (!this.filmForm.title) {
        this.$message.error("请输入影片标题");
        return false;
      }
      return true;
    },
    submitFilm() {
     
      // 调用接口上传影片
      const formData = new FormData();
      if (this.filmForm.coverFile) {
        formData.append("coverFile", this.filmForm.coverFile);
      }
      formData.append("title", this.filmForm.title);
      formData.append("originalTitle", this.filmForm.originalTitle);
      formData.append("description", this.filmForm.description);
      formData.append("director", this.filmForm.director);
      formData.append("releaseYear", this.filmForm.releaseYear);
      formData.append("duration", this.filmForm.duration);
      formData.append("ticketCount", this.filmForm.ticketCount);
      formData.append("language", this.filmForm.language);
      formData.append("region", this.filmForm.region);
      this.filmForm.actors.forEach((actor, index) => {
        formData.append(`actors[${index}]`, actor);
      });
      this.filmForm.genres.forEach((genre, index) => {
        formData.append(`genres[${index}]`, genre);
      });
      sendRequest.post('/film/admin/addFilm', formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      }).then((res) => {
        this.$message.success("影片添加成功");
        this.dialogFormVisible = false;
        this.$emit("film-added");
      }).catch((err) => {
        console.error("添加影片失败", err);
      }).finally(() => {
        this.submitting = false;
      });
    },
  },
};
</script>

<style scoped>
/* ===== 表单字段 ===== */
.field-label {
  color: #ffffff;
  font-size: 14px;
  margin: 0 0 8px 0;
  line-height: 1;
}

/*============ 封面 ============ */
.cover-wrapper {
  display: flex;
  flex-direction: column;
}

/*============ 右侧字段组 ============ */
.fields-group {
  display: flex;
  flex-direction: column;
}

/* ==========数量提示============== */
/* .field-hint {
  color: #888888;
  font-size: 12px;
  margin-top: 6px;
  line-height: 1;
} */

/*============ 简介区域 ============ */
.desc-section {
  margin-top: 24px;
}

.addFilmCard {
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
/* 弹窗表单 */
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
  border: 1px dashed #888888;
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

/*============ 数字输入框 ============ */
.num-input {
  width: 100%;
}

/*============ 标签选择器 ============ */
.tag-select {
  width: 100%;
}
::v-deep .tag-select .el-select__tags {
  max-height: 60px;
  overflow-y: auto;
}
::v-deep .tag-select .el-tag {
  background-color: #ff564033;
  border-color: #ff5640b1;
  color: #ffffff;
}
::v-deep .tag-select .el-tag__close {
  color: #ffffff;
}
::v-deep .tag-select .el-tag__close:hover {
  background-color: #ff5640;
  color: #ffffff;
}
::v-deep .tag-select .el-select__input {
  color: #ffffff;
}
</style>