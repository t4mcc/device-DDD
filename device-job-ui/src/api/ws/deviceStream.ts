import type { DeviceStatus } from "@/api/interface/deviceControl";

/**
 * 设备实时通道客户端（原生 WebSocket + JSON）。
 *
 * 报文：
 * - 出站：subscribe / unsubscribe / resync
 * - 入站：snapshot / event / error，均带设备级 seq
 */
export type DeviceStreamStatus = "connecting" | "open" | "closed";

export interface DeviceStreamEventMessage {
  type: "event";
  event: string;
  deviceId?: string | number;
  seq?: string | number;
  ts?: string | number;
  payload?: Record<string, unknown>;
}

export interface DeviceStreamErrorMessage {
  type: "error";
  message?: string;
}

export interface DeviceStreamHandlers {
  onStatus?: (status: DeviceStreamStatus) => void;
  onSnapshot?: (payload: DeviceStatus, deviceId: number) => void;
  onEvent?: (event: string, payload: Record<string, unknown>, deviceId: number) => void;
  onError?: (message: string) => void;
}

export interface DeviceStreamOptions {
  url?: string;
  /** 页面隐藏时挂起连接（默认 true） */
  pauseOnHidden?: boolean;
}

const INITIAL_BACKOFF_MS = 1000;
const MAX_BACKOFF_MS = 30000;

/** 解析 WebSocket 地址：相对前缀走当前主机，绝对地址把 http(s) 换为 ws(s) */
function resolveUrl(configured?: string): string {
  const base = (configured || (import.meta.env.VITE_DEVICEJOB_URL as string) || "/devicejob").replace(/\/+$/, "");
  if (/^https?:\/\//i.test(base)) {
    return `${base.replace(/^http/i, "ws")}/ws/devices`;
  }
  const protocol = window.location.protocol === "https:" ? "wss:" : "ws:";
  return `${protocol}//${window.location.host}${base}/ws/devices`;
}

export class DeviceStreamClient {
  private ws: WebSocket | null = null;
  private reconnectTimer: number | undefined;
  private attempts = 0;
  private deviceId = 1;
  private lastSeq = 0;
  private awaitingSnapshot = true;
  private closedByUser = false;
  private suspended = false;
  private readonly url: string;
  private readonly pauseOnHidden: boolean;
  private readonly handlers: DeviceStreamHandlers;

  constructor(handlers: DeviceStreamHandlers = {}, options: DeviceStreamOptions = {}) {
    this.handlers = handlers;
    this.url = resolveUrl(options.url);
    this.pauseOnHidden = options.pauseOnHidden !== false;
  }

  connect(deviceId: number): void {
    this.deviceId = deviceId;
    this.closedByUser = false;
    this.suspended = false;
    this.attempts = 0;
    this.lastSeq = 0;
    this.awaitingSnapshot = true;
    if (this.pauseOnHidden) {
      document.addEventListener("visibilitychange", this.handleVisibility);
    }
    this.open();
  }

  subscribe(deviceId: number): void {
    this.deviceId = deviceId;
    this.lastSeq = 0;
    this.awaitingSnapshot = true;
    this.send({ action: "subscribe", deviceId });
  }

  unsubscribe(deviceId: number): void {
    this.send({ action: "unsubscribe", deviceId });
  }

  /** 请求服务端重发当前状态快照。 */
  resync(): void {
    this.awaitingSnapshot = true;
    this.send({ action: "resync", deviceId: this.deviceId });
  }

  close(): void {
    this.closedByUser = true;
    this.suspended = false;
    this.clearReconnect();
    document.removeEventListener("visibilitychange", this.handleVisibility);
    this.socket()?.close();
    this.ws = null;
    this.emitStatus("closed");
  }

  reconnectNow(): void {
    if (this.closedByUser) return;
    this.attempts = 0;
    this.clearReconnect();
    this.socket()?.close();
    this.open();
  }

  get connected(): boolean {
    return this.ws?.readyState === WebSocket.OPEN;
  }

  private handleVisibility = (): void => {
    if (document.visibilityState === "hidden") {
      this.suspended = true;
      this.clearReconnect();
      this.socket()?.close();
      this.ws = null;
      this.emitStatus("closed");
      return;
    }
    if (this.suspended) {
      this.suspended = false;
      this.attempts = 0;
      this.open();
    }
  };

  private open(): void {
    if (this.closedByUser || this.suspended) return;
    this.clearReconnect();
    this.emitStatus("connecting");
    let socket: WebSocket;
    try {
      socket = new WebSocket(this.url);
    } catch (e) {
      this.scheduleReconnect();
      return;
    }
    this.ws = socket;

    socket.onopen = () => {
      this.attempts = 0;
      this.lastSeq = 0;
      this.awaitingSnapshot = true;
      this.emitStatus("open");
      this.send({ action: "subscribe", deviceId: this.deviceId });
    };
    socket.onmessage = event => this.handleMessage(event.data);
    socket.onerror = () => {
      // 具体错误由 onclose 统一处理
    };
    socket.onclose = () => {
      if (this.ws === socket) this.ws = null;
      if (!this.closedByUser && !this.suspended) {
        this.emitStatus("closed");
        this.scheduleReconnect();
      }
    };
  }

  private handleMessage(raw: unknown): void {
    if (typeof raw !== "string") return;
    let message: Record<string, unknown>;
    try {
      message = JSON.parse(raw) as Record<string, unknown>;
    } catch {
      return;
    }
    const type = message.type;
    const seq = toNumber(message.seq);
    if (type === "snapshot") {
      const deviceId = toNumber(message.deviceId);
      if (seq > 0 && seq < this.lastSeq) return;
      if (seq > 0) this.lastSeq = seq;
      this.awaitingSnapshot = false;
      this.handlers.onSnapshot?.(message.payload as DeviceStatus, deviceId);
      return;
    }
    if (type === "event") {
      if (this.awaitingSnapshot) return;
      if (seq > 0) {
        if (seq <= this.lastSeq) return;
        if (this.lastSeq > 0 && seq > this.lastSeq + 1) {
          this.resync();
          return;
        }
        this.lastSeq = seq;
      }
      const event = String(message.event ?? "");
      const deviceId = toNumber(message.deviceId);
      const payload = (message.payload as Record<string, unknown>) || {};
      this.handlers.onEvent?.(event, payload, deviceId);
      return;
    }
    if (type === "error") {
      this.handlers.onError?.(String(message.message ?? "实时通道返回错误"));
    }
  }

  private send(data: unknown): void {
    const socket = this.socket();
    if (socket && socket.readyState === WebSocket.OPEN) {
      socket.send(JSON.stringify(data));
    }
  }

  private scheduleReconnect(): void {
    this.clearReconnect();
    const delay = Math.min(INITIAL_BACKOFF_MS * 2 ** this.attempts, MAX_BACKOFF_MS);
    this.attempts += 1;
    this.reconnectTimer = window.setTimeout(() => this.open(), delay);
  }

  private clearReconnect(): void {
    if (this.reconnectTimer) {
      window.clearTimeout(this.reconnectTimer);
      this.reconnectTimer = undefined;
    }
  }

  private socket(): WebSocket | null {
    return this.ws;
  }

  private emitStatus(status: DeviceStreamStatus): void {
    this.handlers.onStatus?.(status);
  }
}

function toNumber(value: unknown): number {
  const n = Number(value);
  return Number.isFinite(n) ? n : 0;
}
