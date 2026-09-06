<template>
  <div class="container">
    <div class="loginContainer">
      <h1 style="color: #ff5640">登录</h1>
      <el-form :model="ruleForm" status-icon :rules="rules" ref="ruleForm">
        <el-form-item label="用户名" prop="userName">
          <el-input
            placeholder="请输入用户名"
            clearable
            v-model="ruleForm.userName"
            required
          />
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            placeholder="请输入密码"
            show-password
            v-model="ruleForm.password"
            required
          />
        </el-form-item>
        <el-form-item>
          <el-button
            id="loginBtn"
            type="primary"
            :disabled="loading"
            @click="submitForm('ruleForm')"
            >{{ loading ? "登录中..." : "登录" }}</el-button
          >
          <el-button
            id="registerBtn"
            type="primary"
            plain
            @click="$router.push('/signUp')"
            >注册</el-button
          >
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script>
import sendRequest from "@/router/request";

export default {
  data() {
    var validateName = (rule, val, callback) => {
      if (val === "") {
        return callback(new Error("请输入用户名"));
      }
      // 用户名 4到16位字母，数字
      if (!/^[a-zA-Z0-9]{4,16}$/.test(val)) {
        return callback(
          new Error("用户名应该4到16位字母，数字且不包含空格的组合")
        );
      }
      callback();
    };
    var validatePass = (rule, val, callback) => {
      if (val === "") {
        return callback(new Error("请输入密码"));
      }
      // 密码 8-16位,至少1个大写字母,1个小写字母,1个数字
      if (
        !(/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,16}$/.test(val))
      ) {
        return callback(
          new Error(
            "密码8-16位,至少1个大写字母,1个小写字母,1个数字"
          )
        );
      }
      callback();
    };
    return {
      ruleForm: {
        userName: "",
        password: "",
      },
      loading: false,
      rules: {
        userName: [{ validator: validateName, trigger: "blur" }],
        password: [{ validator: validatePass, trigger: "blur" }],
      },
    };
  },
  methods: {
    submitForm(formObject){
      this.loading = true;
      this.$refs[formObject].validate((valid) => {
        if (valid) {
          sendRequest.post("auth/login",{
            userName:this.ruleForm.userName,
            password:this.ruleForm.password,
        
          }).then(
            (resp)=>{
              this.$authStore.login(resp.data.accessToken,resp.data.refreshToken)
              
              this.$router.push({ name: "Index" });
            }).catch(()=>{});
        }
      })
      this.loading = false;
    }
  },
};
</script>

<style scoped>
.container {
  background-color: #000;
  width: 100%;
  inset: 0;
  position: fixed;
}
/* ========登录按钮===== */
::v-deep #loginBtn {
  background-color: #ff5640;
  color: #ffffff;
  border: none;
}
::v-deep #loginBtn:hover {
  background-color: #ff5640dc;
}
::v-deep #loginBtn:active {
  background-color: #ff5640b1;
}

/* ========注册按钮===== */
::v-deep #registerBtn {
  background-color: #ff523b00;
  color: #ffffff;
  border: none;
  border: 1px solid #ff5640dc;
}
::v-deep #registerBtn:hover {
  background-color: #ff523b;
}

::v-deep .el-form-item__label {
  color: #ffffff;
}
::v-deep .el-input__inner {
  background-color: #1a1a1a; /* 输入框背景色 */
  color: #ffffff; /* 输入文字颜色 */
  border: 1px solid #4a4242; /* 边框颜色 */
}
::v-deep .el-input__inner:focus {
  border-color: #ff5640;
}
.errMsg {
  color: red;
}

.loginContainer {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 400px;
  padding: 40px;
  background-color: #000000;
  border-radius: 5px;
  box-shadow: 0 2px 4px #ff5640, 0 0 6px #ff5640;
}
</style>
