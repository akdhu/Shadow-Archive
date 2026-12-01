const { defineConfig } = require('@vue/cli-service')
module.exports = defineConfig({
  transpileDependencies: true,
  lintOnSave: false,
  devServer:{
    port:8080,
    open:true,
    proxy:{
      '/api':{
        target:'http://localhost:80',
        // pathRewrite:{'^/api':''},
        changeOrigin:true,
      }
    }
  },
})
