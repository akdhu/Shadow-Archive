<template>
  <div class="container">
    <div class="signUp">
      <el-form
        :model="ruleForm"
        status-icon
        :rules="rules"
        ref="ruleForm"
        label-width="100px"
        class="demo-ruleForm"
      >
        <el-form-item label="用户名" prop="userName">
          <el-input v-model="ruleForm.userName" clearable> </el-input>
        </el-form-item>

        <el-form-item label="密码" prop="password">
          <el-input
            type="password"
            v-model="ruleForm.password"
            autocomplete="off"
            show-password
          ></el-input>
        </el-form-item>

        <el-form-item label="确认密码" prop="checkPass">
          <el-input
            type="password"
            v-model="ruleForm.checkPass"
            autocomplete="off"
          ></el-input>
        </el-form-item>

        <el-form-item label="手机号" prop="phoneNumber">
          <el-input v-model="ruleForm.phoneNumber" />
        </el-form-item>

        <el-form-item label="验证码" prop="verifyCode">
          <div class="verifyCodeWrapper">
            <el-input v-model="ruleForm.verifyCode" class="verifyCode" />
            <el-button
              class="btn"
              plain
              type="primary"
              @click="getCode"
              :disabled="ruleForm.codeTime.counting"
              >{{
                ruleForm.codeTime.counting
                  ? ruleForm.codeTime.second + "秒后重试"
                  : "获取验证码"
              }}</el-button
            >
          </div>
        </el-form-item>

        <el-form-item>
          <el-button
            class="btn"
            type="primary"
            @click="submitForm('ruleForm')"
            :disabled="limitClick"
            >{{ limitClick ? "注册中..." : "注册" }}</el-button
          >
          <el-button @click="resetForm('ruleForm')" id="resetBtn"
            >重置</el-button
          >
        </el-form-item>
      </el-form>
      <el-link
        :underline="false"
        @click="
          () => {
            $router.push('/login');
          }
        "
        >已有账号？返回登录</el-link
      >
    </div>
  </div>
</template>
<script>
import sendRequest from "@/router/request";

export default {
  /*
用户输入密码，离开输入框（blur）
         ↓
<el-input> 触发 blur 事件
         ↓
Element UI 找到父级 <el-form-item prop="pass">
         ↓
去 rules 里找 rules.pass
         ↓
执行 validatePass(rule, value, callback)
         │
         ├─ value === "" ? 是 → callback(new Error("请输入密码"))
         │
         └─ value 有内容
                ↓
                this.ruleForm.checkPass !== "" ?
                │
                ├─ 是 → this.$refs.ruleForm.validateField("checkPass")
                │            ↓
                │       找到 prop="checkPass" 的 el-form-item
                │            ↓
                │       去 rules 里找 rules.checkPass
                │            ↓
                │       执行 validatePass2(rule, value, callback)
                │            ↓
                │       比较 value !== this.ruleForm.pass ?
                │            ├─ 不一致 → callback(new Error("两次输入密码不一致!"))
                │            └─ 一致 → callback()
                │
                └─ 否 → 跳过联动校验
                ↓
                callback()  ← 密码自身校验通过
    */
  data() {
    var validateName = (rule, value, callback) => {
      if (value === "") {
        return callback(new Error("请输入用户名"));
      }
      //用户名 4到16位字母，数字
      if (!/^[a-zA-Z0-9]{4,16}$/.test(value)) {
        return callback(
          new Error("用户名应该4到16位字母，数字且不包含空格的组合")
        );
      }
      callback();
    };
    var validatePass = (rule, value, callback) => {
      if (value === "") {
        return callback(new Error("请输入密码"));
      }
      //   // 是否有空格字符
      //   if (/\s/.test(value)) {
      //     return callback(new Error("密码不能包含空格"));
      //   }
      // 密码 8-16位,至少1个大写字母,1个小写字母,1个数字
      if (!/^(?=.*[a-z])(?=.*[A-Z])(?=.*\d).{8,16}$/.test(value)) {
        return callback(
          new Error("密码8-16位,至少1个大写字母,1个小写字母,1个数字")
        );
      }
      if (this.ruleForm.checkPass !== "") {
        this.$refs.ruleForm.validateField("checkPass");
      }
      callback();
    };
    var validatePass2 = (rule, value, callback) => {
      if (value === "") {
        callback(new Error("请再次输入密码"));
      } else if (value !== this.ruleForm.password) {
        callback(new Error("两次输入密码不一致!"));
      } else {
        callback();
      }
    };
    var checkVerifyCode = (rule, val, callback) => {
      if (val === "") {
        return callback(new Error("请输入验证码"));
      }
      // 判断验证码是否正确
      if (val !== this.ruleForm.correctCode) {
        return callback(new Error("验证码错误"));
      }
      callback();
    };
    var checkPhone = (rule, val, callback) => {
      if (val === "") {
        return callback(new Error("请输入手机号"));
      }
      // ^1  以1开头,[3456789]第2位第三位朝后可以是任意数字  并且最后结尾必须是数字
      if (!/^1[3456789]\d{9}$/.test(val)) {
        return callback(new Error("手机号格式不正确"));
      }
      callback();
    };
    return {
      ruleForm: {
        userName: "",
        password: "",
        checkPass: "",
        phoneNumber: "",
        verifyCode: "",
        correctCode: "",
        codeTime: {
          counting: false,
          second: 60,
          timer: null,
        },
      },
      rules: {
        userName: [{ validator: validateName, trigger: "blur" }],
        password: [{ validator: validatePass, trigger: "blur" }],
        checkPass: [{ validator: validatePass2, trigger: "blur" }],
        verifyCode: [{ validator: checkVerifyCode, trigger: "blur" }],
        phoneNumber: [{ validator: checkPhone, trigger: "blur" }],
      },
      limitClick: false,
    };
  },
  methods: {
    submitForm(formObject) {
      this.limitClick = true;
      this.$refs[formObject].validate((valid) => {
        if (valid) {
          sendRequest
            .post("/auth/signUp", {
              userName: this.ruleForm.userName,
              password: this.ruleForm.password,
              phone: this.ruleForm.phoneNumber,
            })
            .then(
              (res) => {
                this.$authStore.login(res.data.accessToken,res.data.refreshToken)
                this.message="注册成功";
                this.$router.replace({ name: "Index" });
                this.limitClick = false;
              }
            );
        }
      });
      
    },
    resetForm(formName) {
      this.$refs[formName].resetFields();
    },

    // ===========获取验证码=====================
    getCode() {
      this.ruleForm.codeTime.counting = true; // 设置时间防止多次发送请求

      sendRequest
        .get("/auth/getVerifyCode")
        .then((resp) => {
          this.ruleForm.correctCode = resp.data;
          this.$message({
            message: "验证码:" + resp.data + " 60秒内有效",
            type: "success",
            showClose: true,
            duration: 5000,
          });
        })
        .catch((err) => {
          if (err.response.status === 500) {
            this.$message({
              message: "无法获取验证码请稍后再试",
              type: "error",
              showClose: true,
              duration: 2000,
            });
          }
        });

      this.ruleForm.codeTime.timer = setInterval(() => {
        var count = this.ruleForm.codeTime.second--;
        if (count <= 0) {
          this.ruleForm.correctCode = "";
          clearInterval(this);
          this.ruleForm.codeTime.counting = false;
        }
      }, 1000);
    },
  },
  beforeDestroy() {
    if (this.ruleForm.codeTime.timer) {
      clearInterval(this.ruleForm.codeTime.timer);
    }
  },
};
</script>

<style scoped>
.container {
  width: 100%;
  position: fixed;
  inset: 0;
  background-color: black;
}
.container ::v-deep .el-input__inner {
  background-color: #1a1a1a; /* 输入框背景色 */
  color: #ffffff; /* 输入文字颜色 */
  border: 1px solid #4a4242; /* 边框颜色 */
}
.container ::v-deep .el-input__inner:focus {
  border-color: #ff5640;
}
.container ::v-deep .el-form-item__label {
  color: rgb(251, 250, 250);
}
.container ::v-deep .btn {
  background-color: #ff5640;
  color: #ffffff;
  border: none;
}
.container ::v-deep .btn:hover {
  background-color: #ff5640dc;
}
.container ::v-deep .btn:active {
  background-color: #ff5640b1;
}
.container ::v-deep #resetBtn {
  background-color: #ff523b00;
  color: #ffffff;
  border: none;
  border: 1px solid #ff5640dc;
}
.container ::v-deep #resetBtn:hover {
  background-color: #ff523b;
}
.container ::v-deep .el-link:hover {
  color: #ff5640b1;
}
.signUp {
  position: fixed;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 400px;
  padding: 40px;
  background-color: #000000;
  border-radius: 5px;
  box-shadow: 0 2px 4px #da5555, 0 0 6px #ff2003;
}
.verifyCodeWrapper {
  display: flex;
  align-items: center;
  gap: 10px;
}
.verifyCodeWrapper .el-input {
  flex: 1;
}
</style>
