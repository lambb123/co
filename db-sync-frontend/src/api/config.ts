// 后端基础配置
export const API_BASE_URL = 'http://localhost:8080/db-sync/api';

// 请求超时配置
export const REQUEST_TIMEOUT = 10000;

// 请求头配置
export const getHeaders = () => ({
  'Content-Type': 'application/json',
  'Accept': 'application/json',
});