import axios from "axios";
import { Message } from "element-ui";
import router from "@/router";


var sendRequest = axios.create({
    baseURL: '/api',
    timeout: 10000
});

sendRequest.interceptors.request.use((config) => {
    
    var accessToken = localStorage.getItem("accessToken");
    var refreshToken = localStorage.getItem("refreshToken");
    
    if (accessToken) {
        config.headers['Authorization'] = accessToken;
    }
    if(refreshToken){
        config.headers['RefreshToken'] = refreshToken;
    }
    return config;
})

sendRequest.interceptors.response.use(
    (res) => {
        if(res.status !== 200){
            return Promise.reject(new Error("请求失败"));
        }
        
        return res;
    },(err)=>{
        if(err){
                    switch(err.response.status){
            case 401:
                localStorage.removeItem("accessToken");
                localStorage.removeItem("refreshToken");
                Message.error("登录过期，请重新登录");
                router.push({ name: 'Login' });
                break;
            case 403:
                Message.error("没有权限访问");
                break;
            case 404:
                Message.error(err.response.data);
                break;
            case 500:
                Message.error("服务器内部错误");
                break;
            default:
                Message.error(err.message);
        }
        }

        return Promise.reject(err);
    }
)

export default sendRequest;