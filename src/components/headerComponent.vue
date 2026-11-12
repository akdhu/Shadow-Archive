<template>
  <div class="headerComponent">
    <el-menu
      :default-active="activeIndex"
      class="el-menu-demo"
      mode="horizontal"
      background-color="black"
      text-color="#fff"
      active-text-color="#ff5640"
      @select="handleSelect"
    >
      <el-menu-item index="1">首页</el-menu-item>

      <el-menu-item id="searchItem" index="2">
        <el-autocomplete
          v-model="searchInput"
          :trigger-on-focus="false"
          :fetch-suggestions="querySearch"
          placeholder="输入片名搜索"
          :select-when-unmatch="true"
          @keyup.enter.native="handleSearch"
          @select="handleSearch"
        >
          <template slot="suffix">
            <i class="el-icon-search el-input__icon" @click="handleSearch"></i>
          </template>
        </el-autocomplete>
      </el-menu-item>

      <el-submenu index="3" v-if="authRole">
        <template slot="title">管理</template>
        <el-menu-item index="3-1">影片上新</el-menu-item>
        <el-menu-item index="3-2">排片管理</el-menu-item>
      </el-submenu>

      <el-menu-item id="login" index="4" v-if="!loggedIn"> 登录 </el-menu-item>

      <el-submenu id="login" index="4" v-else>
        <template slot="title">{{ userName }}</template>
        <el-menu-item index="4-1">退出登录</el-menu-item>
      
        <el-menu-item index="4-2">我的订单</el-menu-item>
      </el-submenu>
    </el-menu>
  </div>
</template>

<script>
import sendRequest from "@/router/request";

export default {
  name: "Header",
  data() {
    return {
      activeIndex: "1",
      activeIndex2: "3",

      // 搜索
      searchInput: "",
      menu: [],
    };
  },
  computed: {
    authRole() {
      return this.$authStore.role === "1";
    },
    loggedIn() {
      return this.$authStore.isLoggedIn;
    },
    userName() {
      return this.$authStore.userName;
    },
  },
  methods: {
    handleSelect(key) {
      if (key === "4-1" && this.loggedIn) {
        this.$authStore.logOut();
        return;
      }
      var routeMap = {
        1: "/",
        "3-1": "/filmManagement",
        "3-2": "/filmSchedule",
        4: "/Login",
        "4-2": "/order",
      };
      this.$router.push(routeMap[key]).catch(() => {});
    },

    querySearch(queryString, callback) {
      if (queryString) {
        this.searchState(queryString, callback);
      } else {
        callback(["请输入内容"]);
      }
    },
    searchState(queryString, callback) {
      console.log("搜索关键字：" + queryString);
      // ES查询返回关键字
      sendRequest("/film/filmKeyWord", {
        params: {
          keyWord: queryString,
        },
      })
        .then((res) => {
          console.log(res);
          const suggestions = res.data.map((item) => ({
            value: item.title,
          }));
          callback(suggestions);
        })
        .catch((err) => {
          if (err.response.status === 500) {
            this.$message.error("掘地三尺，此地无银");
          }
        });
    },
    handleSearch() {
      console.log("搜索结果：" + this.searchInput);
      if (this.searchInput.trim()) {
        this.$router
          .push({
            name: "SearchAll",
            query: {
              q: this.searchInput,
            },
          })
          .catch(() => {});
      }
    },
  },
};
</script>

<style scoped>
.headerComponent {
  background-color: #000000;
  position: relative;
}

/* 搜索框位置 */
::v-deep #searchItem:hover {
  background-color: #000000f0 !important;
}

.el-menu {
  margin: 0 100px;
}

/* 搜索输入框 */
::v-deep .el-input__inner {
  background-color: #000000;
}

::v-deep .el-input__inner:focus {
  border: 1px solid #ff5640;
}

#login {
  margin-left: auto;
  position: absolute;
  right: 0;
}
</style>