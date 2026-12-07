"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { ApiError, envoyUrl } from "@/services/backend-api";
import { messagingApi, type ChatMessage } from "@/services/messaging-api";

export type ChatEvent =
  | { type: "ready" | "disconnected" | "inbox" }
  | { type: "message"; conversationId: string; clientMessageId?: string; message: ChatMessage }
  | { type: "error"; conversationId: string; clientMessageId?: string; detail: string };

type Listener = (event: ChatEvent) => void;

export function useRecruitmentSocket() {
  const socket = useRef<WebSocket | null>(null);
  const isReady = useRef(false);
  const listeners = useRef(new Set<Listener>());
  const [connected, setConnected] = useState(false);
  const [connectionError, setConnectionError] = useState("");

  const subscribe = useCallback((listener: Listener) => {
    listeners.current.add(listener);
    return () => { listeners.current.delete(listener); };
  }, []);

  const send = useCallback((conversationId: string, body: string, clientMessageId: string) => {
    const connection = socket.current;
    if (!connection || connection.readyState !== WebSocket.OPEN || !isReady.current) {
      throw new Error("Mất kết nối tin nhắn. Hãy thử lại khi kết nối được khôi phục.");
    }
    connection.send(JSON.stringify({ type: "send", conversationId, body, clientMessageId }));
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    let retry: ReturnType<typeof setTimeout>;
    let handshake: ReturnType<typeof setTimeout>;
    let delay = 1000;

    function reconnect() {
      if (controller.signal.aborted) return;
      retry = setTimeout(connect, delay);
      delay = Math.min(delay * 2, 15000);
    }

    async function connect() {
      try {
        const access = await messagingApi.socketTicket(controller.signal);
        if (controller.signal.aborted) return;
        const url = new URL(envoyUrl(access.url), window.location.origin);
        if (url.protocol === "http:") url.protocol = "ws:";
        if (url.protocol === "https:") url.protocol = "wss:";
        const connection = new WebSocket(url, ["aresa-chat", access.ticket]);
        socket.current = connection;
        handshake = setTimeout(() => connection.close(), 10000);

        connection.onmessage = ({ data }) => {
          if (controller.signal.aborted || socket.current !== connection || typeof data !== "string") return;
          let event: ChatEvent;
          try {
            event = JSON.parse(data) as ChatEvent;
          } catch {
            connection.close();
            return;
          }
          if (!event || typeof event.type !== "string") return;
          if (event.type === "ready") {
            clearTimeout(handshake);
            delay = 1000;
            isReady.current = true;
            setConnected(true);
            setConnectionError("");
          }
          listeners.current.forEach((listener) => listener(event));
        };
        connection.onclose = () => {
          clearTimeout(handshake);
          if (controller.signal.aborted || socket.current !== connection) return;
          socket.current = null;
          isReady.current = false;
          setConnected(false);
          listeners.current.forEach((listener) => listener({ type: "disconnected" }));
          reconnect();
        };
        connection.onerror = () => connection.close();
      } catch (error) {
        if (controller.signal.aborted) return;
        if (error instanceof ApiError && [401, 403].includes(error.status)) {
          setConnectionError("Phiên đăng nhập đã hết hiệu lực. Hãy đăng nhập lại.");
          return;
        }
        setConnectionError("Chưa kết nối được tin nhắn. Đang thử lại…");
        reconnect();
      }
    }

    void connect();
    return () => {
      controller.abort();
      clearTimeout(retry);
      clearTimeout(handshake);
      isReady.current = false;
      socket.current?.close();
      socket.current = null;
    };
  }, []);

  return { connected, connectionError, send, subscribe };
}

export type RecruitmentSocket = ReturnType<typeof useRecruitmentSocket>;
