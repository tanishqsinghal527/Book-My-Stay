import { api } from "@/lib/api/client";
import type { UploadImageResDTO } from "@/types/backend";

export const imagesApi = {
  upload: async (file: File, onProgress?: (progress: number) => void) => {
    const formData = new FormData();
    formData.append("file", file);
    const { data } = await api.post<UploadImageResDTO>("/api/v1/images/upload", formData, {
      headers: { "Content-Type": "multipart/form-data" },
      onUploadProgress: (event) => {
        if (!event.total) return;
        onProgress?.(Math.round((event.loaded * 100) / event.total));
      },
    });
    return data;
  },
  delete: async (publicId: string) => {
    const { data } = await api.delete<Record<string, unknown>>("/api/v1/images/delete", { params: { publicId } });
    return data;
  },
};
