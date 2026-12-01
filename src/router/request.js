import axios from "axios";
import { Message } from "element-ui";
import router from "@/router";
import authStore from "@/authStore";

let isRefreshing = false;
let refreshSubscribers = [];

var sendRequest = axios.create({
    baseURL: '/api',
    timeout: 10000
});

sendRequest.interceptors.request.use((config) => {

    var accessToken = localStorage.getItem("accessToken");

    if (accessToken) {
        config.headers['Authorization'] = accessToken;
    }

    return config;
})

sendRequest.interceptors.response.use(
    (res) => {
        if (res.status !== 200 && res.status !== 204) {
            return Promise.reject(new Error("请求失败"));
        }

        return res;
    }, (err) => {
        if (err) {
            switch (err.response.status) {
                case 401:
                    if (err.response.data.businessCode === 40104) {
                       
                        // 把所有的请求都放到队列中
                        new Promise(
                            (resolve) => {
                                refreshSubscribers.push((newToken) => {
                                    config.headers['Authorization'] = newToken;
                                    resolve(sendRequest(config));
                                });
                            }
                        )
                        // 没有发送刷新token请求，获取锁
                        if (!isRefreshing) {
                            isRefreshing = true;
                            const refreshTooken = localStorage.getItem("refreshToken");
                            refreshTooken ? refresh(refreshTooken) : router.push({ name: 'Login' });
                        }
            
                    }
                    Message.error("登录状态已失效，请重新登录");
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
);

const reSendRequest = axios.create({
    baseURL: '/api',
    timeout: 10000
})

function refresh(token) {
    reSendRequest.post('/auth/refresh', {
        userInfo: authStore.userInfo
    }, {
        headers: {
            'Refresh-Token': token
        }
    }).then(res => {
        console.log(res)
        localStorage.setItem("accessToken", res.data.accessToken);
        localStorage.setItem("refreshToken", res.data.refreshToken);
        callRefresh(res.data.accessToken);

    }).catch(err => {
        isRefreshing = false;
        console.log(err.response)
        // 刷新失败视为登录状态失效，清除本地 token 并跳转登录页
        if (err.response && err.response.status === 401) {
            authStore.logOut();
            Message.error("登录状态已失效，请重新登录");
            router.push({ name: 'Login' });
        }
    })
}

function callRefresh(token) {
    refreshSubscribers.forEach(requestToken => requestToken(token));
    refreshSubscribers = [];
    isRefreshing = false;
}

export default sendRequest;