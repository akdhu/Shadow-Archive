<template>
  <el-empty>
    <el-button class="addFilmBtn" type="primary" size="primary">影片上新</el-button>
  </el-empty>
</template>

<script>
import sendRequest from '@/router/request'
export default {
  created(){
    sendRequest.get('/getFilmList').then(
      (res)=>{
        console.log(res);
      }
    ).catch((err)=>{
      console.log(err);
    })
  },
  computed:{

  }
}
</script>

<style scoped>
.el-empty{
  background-color: #000000;
}
.addFilmBtn{
  background-color: #ff5640;
  border-color: #ff5640;
}
.addFilmBtn:hover{
  background-color: #ff5640dc;
}
.addFilmBtn:active{
  background-color: #ff5640b1;
}
</style>