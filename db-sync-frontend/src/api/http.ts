import axios, { type AxiosResponse, type AxiosRequestConfig } from 'axios';
import { API_BASE_URL, REQUEST_TIMEOUT, getHeaders } from './config';
import { ElMessage } from 'element-plus';

// 创建axios实例
const http = axios.create({
  baseURL: API_BASE_URL,
  timeout: REQUEST_TIMEOUT,
  headers: getHeaders(),
});

// 请求拦截器
http.interceptors.request.use(
  (config) => {
    console.log('发送请求:', config.method?.toUpperCase(), config.url);
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器 - 返回具体的数据而不是完整的响应对象
http.interceptors.response.use(
  (response: AxiosResponse) => {
    // 直接返回数据部分，让TypeScript能正确推断类型
    return response.data;
  },
  (error) => {
    const errorMessage = error.response?.data?.message || error.message || '请求失败';
    ElMessage.error(`请求失败: ${errorMessage}`);
    return Promise.reject(error);
  }
);

// 封装HTTP方法，提供更好的类型支持
export const httpClient = {
  get: <T>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return http.get(url, config);
  },
  post: <T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> => {
    return http.post(url, data, config);
  },
  put: <T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> => {
    return http.put(url, data, config);
  },
  delete: <T>(url: string, config?: AxiosRequestConfig): Promise<T> => {
    return http.delete(url, config);
  }
};

export default httpClient;