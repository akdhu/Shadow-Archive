import Vue from 'vue'

function parseJwt(accessToken){
    try{
        // 截取载荷
        const base64Url = accessToken.split('.')[1]
        // 将base64Url转成base64
        const base64 = base64Url.replace(/-/g,'+').replace(/_/g,'/')
        // 将base64转成json字符串
        const jsonPayload = decodeURIComponent(
            // 解码base64字符串
            atob(base64)
            .split('')
            .map( c =>'%'+('00'+c.charCodeAt(0).toString(16)).slice(-2))
            .join('')
        );
        return JSON.parse(jsonPayload)
    }catch(e){
        return null
    }
}

// 获取登录状态
const accessToken = localStorage.getItem('accessToken');


export default Vue.observable({
    token: accessToken,
    isLoggedIn: !!accessToken,

    get isLogin(){
        return this.isLoggedIn;
    },

    get userInfo(){
        return this.token ? parseJwt(this.token) : null
    },

    get role(){
        return this.token ? this.userInfo.role : null
    },
    get userName(){
        return this.token ? this.userInfo.userName : null
    },
    // 登录成功时传信息
    login(accessToken,refreshToken){
        this.token = accessToken
        this.isLoggedIn = true
        localStorage.setItem('accessToken',accessToken)
        localStorage.setItem('refreshToken',refreshToken)    
    },

    logOut(){
        this.token=null
        this.role=null
        this.isLoggedIn=false
        localStorage.removeItem('accessToken')
        localStorage.removeItem('refreshToken')
        localStorage.removeItem('uRole')
        location.reload()
        
    }
});