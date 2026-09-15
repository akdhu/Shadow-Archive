<template>
  <div class="pagination-wrap">
    <el-pagination
      :page-size="pageSize"
      :pager-count="11"
      :current-page="currentPage"
      :hide-on-single-page="false"
      layout="prev,total, pager, next"
      :total="totalElement"
      @current-change="handleCurrentChange"
    >
    </el-pagination>
  </div>
</template>

<script>
export default {
  data() {
    return {
        pageing:{
            total: totalElement,
            size: pageSize,
            current: currentPage,
        }
    };
  },
  props: {
    pageProp: {
      type: Object,
      required: true,
    },
  },
  computed: {
    pageSize() {
      return this.pageProp.pageSize;
    },
    totalElement() {
      return this.pageProp.totalElements;
    },
    currentPage() {
      return this.pageProp.pageable.pageNumber===null ? 1 : this.pageProp.pageable.pageNumber + 1;
    },
  },
  methods: {
    handleCurrentChange(newPage){
      console.log(newPage);
        this.$emit("page-change", newPage);
    },

  },
};
</script>

<style scoped>
.pagination-wrap ::v-deep .el-pagination {
  background-color: #000000;
}

.pagination-wrap ::v-deep .el-pagination button,
.pagination-wrap ::v-deep .el-pagination .el-pager {
  background-color: transparent;
}
.pagination-wrap ::v-deep .el-pagination button:hover {
  color: #ff5640;
}
.pagination-wrap ::v-deep .el-pagination .el-pager li {
  background-color: transparent;
  color: #fff;
}
.pagination-wrap ::v-deep .el-pagination .el-pager li.active {
  background-color: #ff5640;
  color: #fff;
}
.pagination-wrap ::v-deep .el-pagination .el-pager li:hover {
  color: #ff6600;
}
.pagination-wrap ::v-deep .el-pagination button:disabled {
  background-color: transparent;
}
</style>