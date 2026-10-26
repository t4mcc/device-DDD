import axios from "axios";
import { ElMessage } from "element-plus";

/**
 * device-job 设备后端（端口 8081）专用请求实例。
 * 开发环境经 Vite 代理前缀 /devicejob 转发；代理会剥离 /devicejob，
 * 因此后端收到的仍是 /api/devices/**、/api/tasks/**。
 */
const BASE_URL = (import.meta.env.VITE_DEVICEJOB_URL as string) || "/devicejob";

const deviceJob = axios.create({
  baseURL: BASE_URL,
  timeout: 15000
});

deviceJob.interceptors.response.use(
  response => {
    const body = response.data;
    // 后端统一返回 R{code,data,msg}
    if (body && typeof body === "object" && "code" in body) {
      if (body.code !== 0 && body.code !== "0") {
        ElMessage.error(body.msg || "请求失败");
        return Promise.reject(body);
      }
      return body.data;
    }
    return body;
  },
  error => {
    ElMessage.error(error?.message || "网络错误");
    return Promise.reject(error);
  }
);

export default deviceJob;

/** POST 并返回后端 R.data（payload） */
export function post<T>(url: string, data?: unknown): Promise<T> {
  return deviceJob.post(url, data) as unknown as Promise<T>;
}

/** GET 并返回后端 R.data（payload） */
export function get<T>(url: string, params?: unknown): Promise<T> {
  return deviceJob.get(url, { params }) as unknown as Promise<T>;
}

/** DELETE 并返回后端 R.data（payload） */
export function del<T>(url: string): Promise<T> {
  return deviceJob.delete(url) as unknown as Promise<T>;
}
