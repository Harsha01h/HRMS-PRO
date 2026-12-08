import axios from "axios";
import type { ApiErrorPayload } from "@/types/department";

export function extractApiError(error: unknown, fallbackMessage: string): {
  message: string;
  fieldErrors: Record<string, string>;
} {
  if (axios.isAxiosError<ApiErrorPayload>(error)) {
    const data = error.response?.data;
    return {
      message: data?.message?.trim() || fallbackMessage,
      fieldErrors: data?.fieldErrors ?? {},
    };
  }

  return {
    message: fallbackMessage,
    fieldErrors: {},
  };
}
